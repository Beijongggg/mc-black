"""Build an offline comparison from two directories of GameTest PNGs. Requires Python 3.8+."""
import argparse
import json
import re
import shutil
from pathlib import Path
from urllib.parse import quote

SHOTS = [
    ("nether", "ridge", "山脊远眺"),
    ("nether", "parting", "熔岩退开"),
    ("nether", "open", "地狱门开启"),
    ("end", "before-last", "末颗落珠前"),
    ("end", "eclipse", "星空初现"),
    ("end", "open", "末地门开启"),
    ("end", "three", "珠座全亮"),
]

def collect(source, version):
    found = {}
    for scene, phase, _ in SHOTS:
        pattern = re.compile(rf"{scene}-(\d+)-{phase}\.png$", re.I)
        matches = [(p, match) for p in source.iterdir() if p.is_file() and (match := pattern.search(p.name))]
        if len(matches) != 1:
            raise SystemExit(f"{source} 中 *{scene}-*-{phase}.png 应有一张，实际 {len(matches)} 张")
        path, match = matches[0]
        found[scene, phase] = dict(src=version + "/" + quote(path.name), tick=match[1], path=path)
    return found

def main():
    here = Path(__file__).resolve().parent
    cli = argparse.ArgumentParser(description='将 v1 和 v2 的 GameTest 截图整理为离线对照页')
    cli.add_argument('output', type=Path, nargs='?', default=here, help='输出目录，默认脚本所在目录')
    cli.add_argument('--v1', type=Path, help='从指定目录原样复制初版截图，默认读取输出目录下的 v1/')
    cli.add_argument('--v2', type=Path, help='从指定目录原样复制新版截图，默认读取输出目录下的 v2/')
    cli.add_argument('--previous', type=Path, help='可选的中间版本，允许切换左图')
    args = cli.parse_args()
    dest = args.output.resolve()
    sources = {k: (getattr(args, k) or dest / k).resolve() for k in ('v1', 'v2')}
    if args.previous:
        sources['previous'] = args.previous.resolve()
    for source in sources.values():
        if not source.is_dir():
            raise SystemExit(f'缺少截图目录 {source}')
    shots = {k: collect(source, k) for k, source in sources.items()}
    for k, group in shots.items():
        folder = dest / k
        folder.mkdir(parents=True, exist_ok=True)
        for shot in group.values():
            src = shot.pop('path')
            out = folder / src.name
            if out.resolve() != src.resolve():
                shutil.copyfile(src, out)
    pairs = [
        dict(scene='地狱门' if scene == 'nether' else '末地门', label=label,
             a=shots['v1'][scene, phase], b=shots['v2'][scene, phase],
             previous=shots.get('previous', {}).get((scene, phase)))
        for scene, phase, label in SHOTS
    ]
    pairs.append(dict(scene='末地门', label='落珠前后', a=shots['v2']['end', 'before-last'],
                      b=shots['v2']['end', 'open'], beforeAfter=True))
    template = (here / 'compare.html.in').read_text(encoding='utf-8')
    html = template.replace('__PAIRS__', json.dumps(pairs, ensure_ascii=False))
    if sources['v1'] == sources['v2']:
        html = html.replace('<!--TEST-->', '<b class="test">界面校验中，A 和 B 使用同一批截图。</b>')
    (dest / 'index.html').write_text(html, encoding='utf-8')
    print(dest / 'index.html')

if __name__ == '__main__':
    main()
