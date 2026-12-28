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
    for section, total in [('3d', 156), ('blocks', 33), ('mob', 73), ('plans', 41), ('', 308)]:
        page.select_option('#family', section)
        assert page.inner_text('#count') == f'{total} из 308'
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

    assets = page.evaluate("()=>echoCatalog.all.map(x=>[x.id,!!x.model,!!x.plan])")
    if not args.quick:
        for i, (name, model, plan) in enumerate(assets):
            if model:
                visit(name+'/rig')
            else:
                visit(name+'/icon', False)
                page.evaluate("()=>document.getElementById('sprite').decode()")
            if plan:
                visit(name+'/plan')
            if (i+1) % 70 == 0:
                print(i+1, 'cards tested, issues', failures[-3:], flush=True)
        assert len(assets) == 308

    page.select_option('#rate', '1')
    for width in [320, 365, 390, 530, 768, 851, 1100, 1440]:
        change(width, 820 if width <= 530 else 768)
        for key in ['hel/rig', 'raijin/rig', 'ritual_axe/icon', 'greek_marker/rig/4', 'nameless/hall/floor',
                    'tengu_fan/outfit/2/tengu_fan/1', 'kappa_elder/plan/all/1', 'vodyanoy/plan/-2']:
            visit(key, not key.endswith('/icon'))
            if width == 365 and key in ('hel/rig','vodyanoy/plan/-2'):
                snap('mobile-'+key.split('/')[0])
    if not args.quick:
        change(320, 700)
        for name, model, plan in assets:
            visit(name+'/rig' if model else name+'/icon', model)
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
