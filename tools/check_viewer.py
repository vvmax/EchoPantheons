"""Exercise the unpacked atlas in a real browser, including GPU readback.

Run after tools/preview.py --folios. Needs Playwright and a Chromium binary.
By default there is no server. --http tests the same files on loopback.
"""
import argparse
from contextlib import contextmanager
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import shutil
import threading
from urllib.parse import urlparse

from playwright.sync_api import sync_playwright


class Quiet(SimpleHTTPRequestHandler):
    def log_message(self, fmt, *args):
        pass


@contextmanager
def local(folder, http):
    if not http:
        yield (folder / 'index.html').as_uri()
        return
    with ThreadingHTTPServer(('127.0.0.1', 0), partial(Quiet, directory=folder)) as server:
        worker = threading.Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            yield 'http://127.0.0.1:%d/index.html' % server.server_port
        finally:
            server.shutdown()
            worker.join()


# Read in the same frame as the draw. Browsers may discard the buffer on presentation.
PROBE = """
window.sampleStage = true;
window.drawn = 0;
const proto = WebGL2RenderingContext.prototype, draw = proto.drawElements;
proto.drawElements = function(...args) {
    draw.apply(this, args);
    if (this.canvas.id !== 'stage') return;
    window.drawn++;
    if (!window.sampleStage) return;
    window.sampleStage = false;
    const w=this.drawingBufferWidth, h=this.drawingBufferHeight;
    const data=new Uint8Array(w*h*4);
    this.readPixels(0,0,w,h,this.RGBA,this.UNSIGNED_BYTE,data);
    const colors = new Set();
    let solid=0;
    for (let i=0;i<data.length;i+=4) if (data[i+3]) {
        ++solid;
        if (colors.size<12) colors.add((data[i]<<16)+(data[i+1]<<8)+data[i+2]);
    }
    window.capture = [solid, colors.size, this.getError()];
};
"""

GOTO = """
hash=>{
    window.capture = null;
    window.sampleStage = true;
    if (location.hash==='#'+hash) dispatchEvent(new HashChangeEvent('hashchange'));
    else location.hash=hash;
}
"""

LAYOUT = """
()=>{
    const root=document.documentElement, main=document.querySelector('main');
    const over=Math.max(root.scrollWidth-innerWidth, main.scrollWidth-main.clientWidth);
    const arrows=Array.from(document.querySelectorAll('main button,main select')).filter(el=>{
        const b=el.getBoundingClientRect();
        return b.width && (b.width<20 || b.x<0 || b.right>innerWidth+1);
    }).map(el=>el.id);
    if (over<=1 && !arrows.length) return null;
    const wide=[...main.querySelectorAll('*')].filter(el=>el.getBoundingClientRect().right>innerWidth+1);
    return [innerWidth,over,arrows,wide.slice(0,6).map(el=>el.id||el.className||el.tagName)];
}
"""


def exercise(browser, url, args):
    failures = []
    ctx = browser.new_context(viewport={'width': 1060, 'height': 756}, reduced_motion='reduce',
                              offline=not args.http, service_workers='block')
    allowed = urlparse(url)

    def serve(route):
        req = urlparse(route.request.url)
        if (req.scheme, req.netloc) == (allowed.scheme, allowed.netloc) or req.scheme in ('data', 'blob'):
            route.continue_()
        else:
            failures.append('Unexpected request ' + route.request.url)
            route.abort()

    ctx.route('**/*', serve)
    page = ctx.new_page()
    page.on('pageerror', lambda e: failures.append(str(e)))
    page.on('response', lambda res: failures.append((res.status, res.url)) if res.status >= 400 else None)
    page.add_init_script(PROBE)
    page.set_default_timeout(12000)
    page.goto(url + '#thor/rig')
    page.wait_for_function('()=>window.capture!=null')

    def check_layout(key):
        error = page.evaluate(LAYOUT)
        if error:
            failures.append((key, error))

    def snap(name):
        if args.screenshots:
            page.screenshot(path=args.screenshots / (name + '.png'))

    def visit(key, visual=True):
        page.evaluate(GOTO, key)
        page.wait_for_function("""([item,view])=>{
            const link=document.querySelector('#catalog a[aria-current]');
            return link?.hash==='#'+item && document.getElementById(view).getAttribute('aria-pressed')==='true';
        }""", arg=key.split('/')[:2])
        if visual:
            page.wait_for_function("""()=>window.capture ||
                (!document.getElementById('load').hidden && !document.getElementById('load').textContent.startsWith('Загрузка'))""")
            result = page.evaluate('()=>window.capture')
            if not result:
                raise RuntimeError([key, page.locator('#load').inner_text()])
            solid, colors, error = result
            if solid < 100 or colors < 3 or error:
                failures.append((key, 'render', result))
        check_layout(key)

    def change(width, height):
        page.set_viewport_size({'width': width, 'height': height})
        page.evaluate('()=>new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(()=>r(true))))')

    snap('thor')
    page.select_option('#pose', index=2)
    assert 'Мьёльнир' in page.locator('#pose option:checked').inner_text()
    page.click('#impact')
    page.wait_for_function("()=>document.getElementById('clock').textContent==='0 т.'")
    page.click('#nextTick')
    page.wait_for_function("()=>document.getElementById('clock').textContent==='+1 т.'")
    page.click('#prevTick')
    page.click('#extent')
    assert page.get_attribute('#extent', 'aria-pressed') == 'true'
    page.locator('#stage').press('ArrowLeft')
    assert page.title().startswith('Тор ')
    page.locator('#stage').press('Home')
    page.select_option('#rate', '2')
    page.click('#play')
    page.wait_for_function("()=>document.getElementById('clock').textContent.startsWith('+')")
    page.click('#play')
    assert page.inner_text('#play') == 'Пуск'
    page.fill('#query', 'ничегонигде')
    assert page.is_visible('#empty') and page.is_hidden('#stage')
    page.click('#showAll')
    page.fill('#query', 'мьелЬнир')
    assert page.is_visible('#catalog a[href="#thor"]')
    page.click('#clear')
    for section, total in [('3d', 156), ('blocks', 33), ('mob', 73), ('duel', 68), ('plans', 41), ('', 308)]:
        page.select_option('#family', section)
        assert page.inner_text('#count') == f'{total} из 308'
    visit('thor/duel')
    page.wait_for_selector('#floor')
    assert page.input_value('#move') == '1'
    assert page.locator('#exposure .danger').count() == 2
    for tick in (4, 29):
        page.click('#risk')
        page.wait_for_function('t=>document.getElementById("clock").textContent==="+"+t+" т."', arg=tick)
        assert page.inner_text('#contact') == 'В зоне удара'
    snap('return')
    page.evaluate('()=>{const r=document.getElementById("risk");r.click();r.click()}')
    assert page.evaluate("()=>location.hash.endsWith('/59')")
    page.locator('#floor').press('ArrowRight')
    page.locator('#floor').press('ArrowRight')
    page.wait_for_function('()=>document.getElementById("contact").textContent==="Вне зоны"')
    assert not page.is_enabled('#risk')
    page.click('#target')
    page.wait_for_function('()=>document.getElementById("contact").textContent==="В зоне удара"')
    assert page.is_enabled('#risk')
    page.select_option('#move', '102')
    assert page.input_value('#move') == '102'
    visit('raijin/duel/2/2/0/40')
    page.wait_for_selector('#floor')
    assert page.locator('#pattern option').count() == 8
    assert page.locator('#move option:checked').inner_text() == 'Четыре доли'
    page.select_option('#phase', '1')
    assert page.locator('#move option:checked').inner_text() == 'Три доли'
    page.select_option('#phase', '2')
    assert page.locator('#move option:checked').inner_text() == 'Четыре доли'
    orders = set()
    for i in range(8):
        page.select_option('#pattern',str(i))
        orders.add(page.inner_text('#order'))
    assert len(orders) == 8
    page.click('#impact')
    page.wait_for_function('()=>document.getElementById("clock").textContent==="0 т."')
    snap('rhythm')
    visit('anubis/duel/3/2/4/61')
    assert page.locator('#pattern option').count() == 6
    assert page.input_value('#phase') == '2'
    assert page.input_value('#pattern') == '4'
    assert page.inner_text('#clock') == '+1 т.', page.inner_text('#clock')
    snap('balance')
    page.locator('#floor').press('ArrowLeft')
    saved = page.evaluate('()=>location.hash')
    assert saved.startswith('#anubis/duel/3/2/4/61/-0.500/'), saved
    page.click('#rig')
    page.wait_for_function("""()=>document.querySelector('#pose option:checked')?.textContent.includes('Рисунок 5')""")
    page.wait_for_function("""()=>document.getElementById("clock").textContent==="+1 т." """)
    page.click('#duel')
    page.wait_for_selector('#floor')
    page.wait_for_function("saved=>location.hash===saved", arg=saved)
    assert page.input_value('#phase') == '2'
    assert page.input_value('#pattern') == '4'
    visit('nameless/duel/7/3/0/32')
    snap('duo')
    visit('loki/duel/101/1/0/4')
    assert page.input_value('#move') == '101'
    visit('kappa_elder/duel/999/6/52/500/Infinity/NaN')
    assert page.input_value('#phase') == '1'
    assert 'NaN' not in page.inner_text('#point')
    assert 'Infinity' not in page.inner_text('#point')
    print('Combat playback, contacts, phase selection, eight rhythms, six orders and saved position passed',flush=True)
    for item,title,num in [('ra_staff','Луч',1),('poseidon_trident','Рывок',2),('tengu_fan','Рывок',1)]:
        visit(item+'/rig')
        assert page.locator('#pose option').count()==num+1
        page.select_option('#pose', index=num)
        assert title == page.locator('#pose option:checked').inner_text().strip()
        page.locator('#scrub').evaluate("""s => {s.value=9; s.dispatchEvent(new Event('input'))}""")
        page.wait_for_function("()=>document.getElementById('clock').textContent==='9 т.'")
        if item=='tengu_fan':
            snap('fan-open')
    visit('tengu_fan/outfit/2/tengu_fan/1')
    assert page.is_checked('#crown')
    snap('japan')
    page.uncheck('#crown')
    page.select_option('#wield', 'perun_axe')
    page.select_option('#armour', '3')
    page.wait_for_function("()=>location.hash.endsWith('/3/perun_axe/0') && !document.getElementById('stage').hidden")
    visit('nameless/hall/floor')
    assert '5014' in page.inner_text('#dimension')
    snap('hall')
    visit('kappa_elder/plan/all/1')
    assert page.locator('#offering').evaluate('e=>e.selectedIndex') == 1
    bill = page.inner_text('#shopping')
    page.select_option('#offering', index=0)
    assert bill != page.inner_text('#shopping')
    page.click('#overhead')
    page.locator('#stage').click()
    assert '   ·   X ' in page.text_content('#coords'), page.text_content('#coords')
    page.click('#angle')
    page.select_option('#layer', index=1)
    page.wait_for_selector('#stage')
    assert page.input_value('#layer') != 'all'
    print('Playback, filters, outfit, altar, block picking and shopping passed', flush=True)

    assets = page.evaluate("()=>echoCatalog.all.map(x=>[x.id,!!x.model,!!x.plan,!!x.combat])")
    if not args.quick:
        for i, (name, model, plan, combat) in enumerate(assets):
            if model:
                visit(name+'/rig')
            else:
                visit(name+'/icon', False)
                page.evaluate("()=>document.getElementById('sprite').decode()")
            if combat:
                visit(name+'/duel')
                assert page.is_visible('#floor')
            if plan:
                visit(name+'/plan')
            if (i+1) % 70 == 0:
                print(i+1, 'cards tested, issues', failures[-3:], flush=True)
        assert len(assets) == 308

    visit('thor/duel')
    page.select_option('#rate', '1')
    for width in [320, 365, 390, 530, 768, 851, 1100, 1440]:
        change(width, 820 if width <= 530 else 768)
        for key in ['hel/rig', 'raijin/rig', 'raijin/duel/2/2/0/40', 'zeus/duel/3/2/0/34', 'ritual_axe/icon', 'greek_marker/rig/4', 'nameless/hall/floor',
                    'tengu_fan/outfit/2/tengu_fan/1', 'kappa_elder/plan/all/1', 'vodyanoy/plan/-2']:
            visit(key, not key.endswith('/icon'))
            if '/duel' in key:
                if width <= 530:
                    assert page.is_visible('#enlarge')
                    before = page.evaluate('()=>[location.hash,document.getElementById("clock").textContent]')
                    for active in (True, False):
                        page.click('#enlarge')
                        page.wait_for_function("""on=>{
                            const box=id=>document.getElementById(id).getBoundingClientRect();
                            const m=box('stage'),f=box('floor'),s=box('space');
                            return on ? m.right<=f.left+1 && m.width>f.width && f.right<=s.right :
                                        f.right<=m.left+1 && m.width<f.width && m.right<=s.right;
                        }""",arg=active)
                        check_layout(key+'/focus/'+str(active))
                        if width == 365 and active and key.startswith('raijin'):
                            snap('mobile-focus')
                    assert page.evaluate('()=>[location.hash,document.getElementById("clock").textContent]') == before
                else:
                    assert not page.is_visible('#enlarge')
            if width == 365 and key in ('hel/rig','vodyanoy/plan/-2','raijin/duel/2/2/0/40'):
                snap('mobile-'+key.split('/')[0])
    if not args.quick:
        change(320, 700)
        for name, model, plan, combat in assets:
            visit(name+'/rig' if model else name+'/icon', model)
            if combat:
                visit(name+'/duel')
                assert page.is_visible('#floor')
            if plan:
                visit(name+'/plan')
                page.evaluate("()=>document.querySelectorAll('#instructions details').forEach(e=>e.open=true)")
                check_layout(name+'/expanded')
    page.close()
    # Disabling 3D must leave accessible contact sheets, inventory art and guides.
    alt = ctx.new_page()
    alt.on('pageerror', lambda e: failures.append(str(e)))
    alt.add_init_script("""const context=HTMLCanvasElement.prototype.getContext;
        HTMLCanvasElement.prototype.getContext=function(k,...args){
            return k==='webgl2'?null:context.call(this,k,...args)
        };""")
    alt.goto(url + '#thor/rig')
    alt.wait_for_selector('#load')
    assert 'WebGL 2' in alt.inner_text('#load')
    for mode in ('stand', 'motion'):
        alt.click('#'+mode)
        alt.evaluate("()=>document.getElementById('image').decode()")
    alt.click('#plan')
    assert alt.is_visible('#instructions') and alt.is_visible('#shopping')
    ctx.close()
    assert not failures, (len(failures), failures[:12])
    print('Atlas browser checks passed', flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root', type=Path, default=Path(__file__).resolve().parents[1]/'build/art')
    parser.add_argument('--http', action='store_true')
    parser.add_argument('--quick', action='store_true')
    parser.add_argument('--chromium', default=shutil.which('google-chrome') or shutil.which('chromium'))
    parser.add_argument('--screenshots', type=Path)
    opt = parser.parse_args()
    with local(opt.root.resolve(), opt.http) as url, sync_playwright() as pw:
        browser = pw.chromium.launch(executable_path=opt.chromium, args=['--enable-unsafe-swiftshader'])
        try:
            exercise(browser, url, opt)
        finally:
            browser.close()
