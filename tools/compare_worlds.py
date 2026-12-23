"""Two worlds of one seed, with the mod and without: the same ore at every position, and what changed."""
import json, subprocess, sys, collections, concurrent.futures as cf
CTL, A, B = sys.argv[1:4]; X, Z, N = map(int, sys.argv[4:7]); LOW, HIGH = (int(v) for v in (sys.argv[7:9] or (-64, 63)))
def blocks(sock, cx, cz, y):
    top = min(y + 127, HIGH)
    r = subprocess.run([CTL, '--timeout', '60', '--socket', sock, 'blocks', *map(str, (cx*16, y, cz*16, cx*16+15, top, cz*16+15))], capture_output=True)
    d = json.loads(r.stdout or r.stderr)
    if 'error' in d: raise SystemExit(d['error'])
    if y == LOW and not d['blocks']: raise SystemExit('chunk %d %d is not loaded in %s: go nearer' % (cx, cz, sock))
    return {(b[0], b[1], b[2]): b[3].split('[')[0] for b in d['blocks']}
def ore(b):
    n = b.split(':')[1]
    if not n.endswith('_ore'): return None
    for o in ('nether_gold','nether_quartz','coal','iron','copper','gold','lapis','diamond','emerald','redstone'):
        if n.endswith(o + '_ore'): return o
def main():
    jobs = [(cx, cz, y) for cx in range(X, X+N) for cz in range(Z, Z+N) for y in range(LOW, HIGH, 128)]
    chunks = collections.Counter()
    changed, other, count = collections.Counter(), collections.Counter(), [collections.Counter(), collections.Counter()]
    with cf.ThreadPoolExecutor(4) as pool:
        for a, b in pool.map(lambda j: (blocks(A, *j), blocks(B, *j)), jobs):
            for p in a.keys() | b.keys():
                x, y = a.get(p, 'minecraft:air'), b.get(p, 'minecraft:air')
                for c, v in zip(count, (x, y)):
                    if ore(v): c[ore(v)] += 1
                if x != y:
                    (changed if ore(x) and ore(x) == ore(y) else other)[y + ' -> ' + x] += 1
                    if not (ore(x) and ore(x) == ore(y)): chunks[p[0] >> 4, p[2] >> 4] += 1
    print('ores with   ', dict(sorted(count[0].items()))); print('ores without', dict(sorted(count[1].items())))
    print('restyled'); [print('  %5d %s' % (n, k)) for k, n in changed.most_common(60)]
    print('other differences', sum(other.values()), 'by chunk', dict(chunks.most_common(12))); [print('  %5d %s' % (n, k)) for k, n in other.most_common(25)]
main()
