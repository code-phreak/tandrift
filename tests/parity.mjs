import {execFileSync} from 'node:child_process';
import {strict as assert} from 'node:assert';
import {puzzle, rating} from '../docs/engine.js';

const win = process.platform === 'win32' && !process.env.TANDRIFT_SYSTEM_TOOLS;
const java = win ? '.tools/java/jdk-21.0.13.1+2/bin/java.exe' : process.env.JAVA_HOME + '/bin/java';
const lines = execFileSync(java, ['-cp','.tools/tests','games.tandrift.puzzle.WebParity'],
  {encoding:'utf8', maxBuffer:4*1024*1024}).trim().split(/\r?\n/);
let states=0;
for (const line of lines) {
  const [mode,n,attempts,...expected] = line.split(' ');
  const g = puzzle(+mode,+n,+attempts);
  const seen = new Set([g.start]);
  let hash = 0;
  for (const s of seen) {
    for (let d=0; d<4; d++) seen.add(g.move(s,d));
    hash = (31*hash+s)|0;
    hash = (31*hash+g.distance[s])|0;
    hash = (31*hash+g.hint(s))|0;
  }
  states += seen.size;
  const actual = [g.n,g.walls.toString(16),g.start,g.goal,g.optimal,seen.size,hash];
  assert.equal(actual.join(' '),expected.join(' '),'mode '+mode+' level '+n);
}
assert.deepEqual([2,3,4,5].map(m=>rating(m,2)),[3,2,2,1]);
console.log('Android / browser parity:',lines.length,'boards and',states,'reachable states');
