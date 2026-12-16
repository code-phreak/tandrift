import {puzzle, rating} from './engine.js';

const run = (mode,num=1) => ({mode,num,path:''});
const key = s => s.mode+':'+s.num;
export const validLevel = n => Number.isInteger(n) && n>0 && n<2147483647;
const validMode = m => Number.isInteger(m) && m>=0 && m<=4;
const validPath = path => typeof path === 'string' && !/[^0-3]/.test(path);
export function today(date=new Date()) {
  return Date.UTC(date.getFullYear(),date.getMonth(),date.getDate()) / 86400000;
}

function fresh() {
  return {mode:0, previous:0, runs:[0,1,2,3].map(m=>run(m)).concat(null),
    replay:null, paused:{}, best:{}, light:false, sound:true, haptics:true, quiet:false};
}

function valid(save) {
  const isRun = s => s && validMode(s.mode) && validLevel(s.num) && validPath(s.path);
  return save && validMode(save.mode) && validMode(save.previous) && save.previous<4 &&
    ['light','sound','haptics','quiet'].every(k=>typeof save[k]==='boolean') &&
    Array.isArray(save.runs) && save.runs.length===5 &&
    save.runs.every((s,i)=>s===null ? i===4 && save.mode!==4 : isRun(s) && s.mode===i) &&
    Object.entries(save.paused).every(([k,path])=>validLevel(+k) && validPath(path)) &&
    Object.entries(save.best).every(([k,r])=>/^[0-4]:[1-9]\d*$/.test(k) &&
      validLevel(+k.slice(2)) && validLevel(r.optimal) && validLevel(r.moves) && r.moves>=r.optimal) &&
    (!save.replay || (isRun(save.replay) && save.best[key(save.replay)]));
}

export class Game {
  constructor(storage) {
    this.storage = storage;
    this.temporary = !storage;
    for (const name of ['tandrift.v1','tandrift.backup']) {
      try {
        const save = JSON.parse(storage?.getItem(name) || 'null');
        if (valid(save)) {
          this.save = save;
          this.load();
          return;
        }
      } catch { /* Try the other copy. */ }
    }
    this.save = fresh();
    this.load();
  }
  get run() { return this.save.replay || this.save.runs[this.save.mode]; }
  get state() { return this.states[this.states.length-1]; }
  get moves() { return this.states.length-1; }
  get won() { return this.state===this.board.goal; }
  get stars() { return rating(this.moves,this.board.optimal); }
  get hint() { return this.board.hint(this.state); }
  get best() { return this.save.best[key(this.run)]; }
  load() {
    const s = this.run;
    this.board = puzzle(s.mode,s.num);
    this.states = [this.board.start];
    for (const d of s.path) {
      const next = this.board.move(this.state,+d);
      if (next===this.state || this.won) {
        s.path='';
        this.states.length=1;
        break;
      }
      this.states.push(next);
    }
  }
  persist() {
    if (!this.storage) return;
    const text = JSON.stringify(this.save);
    try {
      this.storage.setItem('tandrift.v1',text);
      this.temporary = false;
    } catch { this.temporary = true; }
    try { this.storage.setItem('tandrift.backup',text); } catch { /* Quota or private mode. */ }
  }
  move(d) {
    if (this.won) return false;
    const next = this.board.move(this.state,d);
    if (next===this.state) return false;
    this.run.path += d;
    this.states.push(next);
    if (this.won && (!this.best || this.best.moves>this.moves)) {
      this.save.best[key(this.run)] = {moves:this.moves,optimal:this.board.optimal};
    }
    this.persist();
    return true;
  }
  undo(restart=false) {
    if (!this.moves) return;
    this.states.length = restart ? 1 : this.states.length-1;
    this.run.path = this.run.path.slice(0,this.moves);
    this.persist();
  }
  change(mode) {
    const save = this.save;
    if (save.mode!==4) save.previous=save.mode;
    save.replay=null;
    save.mode=mode;
    if (mode===4 && save.runs[4]?.num!==today()) save.runs[4]=run(4,today());
    this.load();
    this.persist();
  }
  journey(num,reset=false) {
    if (!validLevel(num)) return;
    const {runs,paused} = this.save;
    const old = runs[0];
    if (reset) {
      this.save.paused={};
      runs[0]=run(0);
    } else {
      const done = old.path.length>0 && this.finished(old);
      if (old.num!==num || done) {
        if (old.path && !done) paused[old.num]=old.path;
        runs[0]={mode:0,num,path:paused[num]||''};
        delete paused[num];
      }
    }
    this.change(0);
  }
  finished(s) {
    if (s===this.run) return this.won;
    const board = puzzle(s.mode,s.num);
    let state = board.start;
    for (const d of s.path) state = board.move(state,+d);
    return state===board.goal;
  }
  replay(id) {
    if (!this.save.best[id]) return;
    this.save.replay=run(...id.split(':').map(Number));
    this.load();
    this.persist();
  }
  get canShuffle() {
    return !this.save.replay && this.save.mode>=1 && this.save.mode<=3;
  }
  shuffle(jump=1+Math.floor(Math.random()*999)) {
    if (!this.canShuffle || !Number.isInteger(jump) || jump<1 || jump>999) return false;
    // Use the same forward jump and collision rules as Journal.shuffle on Android.
    const {mode,num}=this.run, old=this.board;
    let number=(num-1+jump)%2147483646+1;
    const limit=Object.keys(this.save.best).length+32;
    for (let i=0; i<limit; i++) {
      const candidate=run(mode,number);
      if (number!==num && !this.save.best[key(candidate)]) {
        const g=puzzle(mode,number);
        if (g.n!==old.n || g.walls!==old.walls || g.start!==old.start || g.goal!==old.goal) {
          this.save.runs[mode]=candidate;
          this.board=g;
          this.states=[g.start];
          this.persist();
          return true;
        }
      }
      number=number>=2147483646 ? 1 : number+1;
    }
    return false;
  }
  next() {
    if (!this.won && !this.save.replay) return;
    const s=this.save;
    if (s.replay) {
      s.replay=null;
      this.load();
      this.persist();
    } else if (s.mode===4) this.change(s.previous);
    else {
      const num = validLevel(this.run.num+1) ? this.run.num+1 : 1;
      if (s.mode===0) this.journey(num);
      else {
        s.runs[s.mode]=run(s.mode,num);
        this.change(s.mode);
      }
    }
  }
}
