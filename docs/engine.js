// The ordering of states, direction ties and random draws matches the Android game.
export const modes = ['Journey', 'Gentle', 'Focus', 'Expert', 'Daily'];
export const directions = ['left', 'up', 'right', 'down'];
export const dx = [-1,0,1,0], dy = [0,-1,0,1];
export const a = s => s >> 6, b = s => s & 63;
const pair = (x,y) => x << 6 | y;
const range = n => Array.from({length:n}, (_,i) => i);
const bit = i => 1n << BigInt(i);

export function rating(moves, optimal) {
  return moves === optimal ? 3 : moves <= optimal + Math.max(2, Math.floor(optimal/3)) ? 2 : 1;
}

function randomInt(mode, number) {
  // java.util.Random has a 48-bit state and rejects a partial final bucket.
  const mul = 0x5deece66dn, mask = (1n << 48n) - 1n;
  let state = (0x7e91a432562n + 0x2d392dbba339n*BigInt(number) + 0x46bdc34f821n*BigInt(mode) ^ mul) & mask;
  return bound => {
    let bits, value;
    do {
      state = (state*mul + 11n) & mask;
      bits = Number(state >> 17n);
      if ((bound & (bound - 1)) === 0) return Math.floor(bound*bits / 2147483648);
      value = bits % bound;
    } while (bits - value + bound - 1 >= 2147483648);
    return value;
  };
}

class Board {
  constructor(n, walls, start) {
    this.n = n;
    this.walls = walls;
    this.start = start;
    this.cells = range(n*n);
    this.rock = this.cells.map(i => !!(walls & bit(i)));
    this.step = directions.map((_,d) => this.cells.map(i => {
      const x = i%n + dx[d], y = Math.floor(i/n) + dy[d], target = x + y*n;
      return x < 0 || x >= n || y < 0 || y >= n || this.rock[target] ? i : target;
    }));
  }
  move(s,d) {
    return pair(this.step[d][a(s)], this.step[d^2][b(s)]);
  }
  manhattan(x,y) {
    return Math.abs(x%this.n-y%this.n) + Math.abs(Math.floor(x/this.n)-Math.floor(y/this.n));
  }
  connected(first) {
    const seen = new Set([first]);
    for (const i of seen) for (const dir of this.step) seen.add(dir[i]);
    return this.cells.every(i => this.rock[i] || seen.has(i));
  }
  // Opposing moves form a directed graph. Each predecessor either stepped
  // toward the current cell or stayed in place because it was blocked.
  target(goal) {
    this.goal = goal;
    const dist = this.distance = new Int16Array(4096).fill(-1);
    const queue = new Uint16Array(4096);
    let end = 0;
    function add(x,y,length) {
      const t = pair(x,y);
      if (dist[t] < 0) {
        dist[t] = length;
        queue[end++] = t;
      }
    }
    add(a(goal),b(goal),0);
    for (let k=0; k<end; k++) {
      const s = queue[k], x = a(s), y = b(s), len = dist[s]+1;
      for (let d=0; d<4; d++) {
        const u = this.step[d^2][x], v = this.step[d][y];
        if (u !== x && v !== y) add(u,v,len);
        if (this.step[d][x] === x && v !== y) add(x,v,len);
        if (this.step[d^2][y] === y && u !== x) add(u,y,len);
      }
    }
    this.optimal = dist[this.start];
    return this;
  }
  hint(s) {
    for (let d=0; d<4; d++) if (this.distance[this.move(s,d)] === this.distance[s]-1) return d;
    return -1;
  }
}

const intro = [[16386n,267,393],[4100n,331,456],[320n,271,77],[4100n,262,704],[2080n,771,392]];
const tiers = [[4,4,7,1,0],[5,6,10,2,1],[5,8,13,3,2],[6,10,16,3,3],
  [6,13,19,4,4],[7,15,22,5,5],[7,18,26,6,7],[8,21,32,7,9]];
const fallback = [[96,0,192,73],[303106,0,1296,664],[99340,0,1174,460],[67240257,8,1293,215],
  [545325088,12,86,1818],[1075052692,768,2895,396],[34874432,16514,168,813],[446695496,4264968,1418,3967]];

function tier(mode,num) {
  if (mode === 1) return (num-1)%5 < 2 ? 0 : 1;
  if (mode === 2) return 2+(num-1)%3;
  if (mode === 3) return 5+(num-1)%3;
  if (mode === 4) return 2+(num%4+4)%4;
  if (num <= 10) return 0;
  if (num <= 60) return Math.min(6,1+Math.floor((num-11)/9));
  return [5,6,7,4,6,5,7][num%7];
}

export function puzzle(mode,num,attempts=32) {
  if (mode === 0 && num <= 5) {
    const [walls,start,goal] = intro[num-1];
    return new Board(4,walls,start).target(goal);
  }
  const level = tier(mode,num);
  const [n,min,max,stops,excess] = tiers[level], count = n*n;
  const rand = randomInt(mode,num);
  const depth = new Int16Array(4096), blocks = new Uint16Array(4096), q = new Uint16Array(4096);
  for (let attempt=0; attempt<attempts; attempt++) {
    let walls = 0n;
    const rocks = Math.floor(count/6) + rand(1+Math.floor(count/13));
    const cells = range(count);
    for (let i=0; i<rocks+2; i++) {
      const j = i+rand(count-i);
      [cells[i],cells[j]] = [cells[j],cells[i]];
      if (i < rocks) walls |= bit(cells[i]);
    }
    const x = cells[rocks], y = cells[rocks+1];
    const g = new Board(n,walls,pair(x,y));
    if (!g.connected(x) || g.manhattan(x,y)<2) continue;

    // Forward breadth-first search, retaining the least blocking on any shortest path.
    depth.fill(-1);
    let end = 1;
    q[0] = g.start;
    depth[g.start] = blocks[g.start] = 0;
    for (let k=0; k<end; k++) {
      const s = q[k];
      for (let d=0; d<4; d++) {
        const t = g.move(s,d);
        if (t === s) continue;
        const cost = blocks[s] + (a(s) === a(t) || b(s) === b(t) ? 1 : 0);
        if (depth[t] < 0) {
          depth[t] = depth[s]+1;
          blocks[t] = cost;
          q[end++] = t;
        } else if (depth[t] === depth[s]+1) blocks[t] = Math.min(blocks[t],cost);
      }
    }
    const want = min+rand(max-min+1);
    let chosen = -1, choices = 0, best = 100;
    for (let k=1; k<end; k++) {
      const t = q[k], u = a(t), v = b(t), len = depth[t];
      if (len<min || len>max || blocks[t]<stops || u===v || u===y || v===x) continue;
      const da = g.manhattan(x,u), db = g.manhattan(y,v);
      if (Math.min(da,db)<2 || len-Math.max(da,db)<excess) continue;
      const penalty = Math.abs(len-want);
      if (penalty<best) { choices=0; best=penalty; }
      if (penalty===best && rand(++choices)===0) chosen=t;
    }
    if (chosen < 0) continue;
    g.target(chosen);
    if (q.subarray(0,end).every(s => g.distance[s]>=0)) return g;
  }
  const [lo,hi,start,goal] = fallback[level];
  return new Board(n,BigInt(hi)<<32n | BigInt(lo),start).target(goal);
}
