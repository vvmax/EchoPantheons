"""Add a fixed delay to each leg between a localhost client and a test server."""
import argparse
import asyncio
from contextlib import suppress
from pathlib import Path

LOCAL = "127.0.0.1"


async def forward(source, destination, setting):
    clock = asyncio.get_running_loop().time
    pending = asyncio.Queue(maxsize=256)

    async def read():
        while True:
            chunk = await source.read(65536)
            await pending.put((clock() + setting[0], chunk))
            if not chunk:
                return

    reader = asyncio.create_task(read())
    try:
        while True:
            due, chunk = await pending.get()
            if not chunk:
                return
            wait = due - clock()
            if wait > 0:
                await asyncio.sleep(wait)
            destination.write(chunk)
            await destination.drain()
    finally:
        reader.cancel()
        await asyncio.gather(reader, return_exceptions=True)


async def bridge(client, send_client, port, delay):
    send_server = None
    jobs = []
    try:
        server, send_server = await asyncio.open_connection(LOCAL, port)
        jobs = [asyncio.create_task(forward(client, send_server, delay)),
                asyncio.create_task(forward(server, send_client, delay))]
        await asyncio.wait(jobs, return_when=asyncio.FIRST_COMPLETED)
    except OSError as exc:
        print(exc, flush=True)
    finally:
        for job in jobs:
            job.cancel()
        await asyncio.gather(*jobs, return_exceptions=True)
        for writer in (send_client, send_server):
            if writer:
                writer.close()
                with suppress(OSError):
                    await writer.wait_closed()


async def run(args):
    delay = [0.0]

    async def connect(reader, writer):
        await bridge(reader, writer, args.server, delay)

    async with await asyncio.start_server(connect, LOCAL, args.listen):
        print(f"Local port {args.listen} to {args.server}", flush=True)
        while True:
            try:
                value = int(args.setting.read_text().strip())
                if 0 <= value <= 1000 and value != int(delay[0] * 1000):
                    delay[0] = value / 1000
                    print(f"Each way {value} ms", flush=True)
            except (OSError, ValueError):
                pass
            await asyncio.sleep(0.1)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("listen", type=int)
    parser.add_argument("server", type=int)
    parser.add_argument("setting", type=Path, help="Local text file with one-way delay in milliseconds")
    options = parser.parse_args()
    if options.listen == options.server:
        parser.error("Use a different port for the listener")
    try:
        asyncio.run(run(options))
    except KeyboardInterrupt:
        pass
