import {a,b,dx,dy,modes,directions,rating} from './engine.js';
import {Game,today,validLevel} from './game.js';

const $ = selector => document.querySelector(selector);
let storage;
try { storage = localStorage; } catch { /* Storage can be disabled. */ }
const game = new Game(storage), save = game.save;
const board = $('#board'), circle = $('#circle'), diamond = $('#diamond');
const dialog = $('dialog'), options = $('#options');
const dateText = (day,year=false) => new Date(day*86400000).toLocaleDateString('en-US',
  {timeZone:'UTC',month:'short',day:'numeric',year:year?'numeric':undefined});
const reduced = () => save.quiet || matchMedia('(prefers-reduced-motion: reduce)').matches;
const isToday = () => !save.replay && game.run.mode===4 && game.run.num===today();
let hint=-1, lastWin=-Infinity;

const arrows = directions.map((name,d)=>{
  const button=document.createElement('button');
  button.setAttribute('aria-label','Move '+name);
  button.innerHTML='<svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><use href="#back" transform="rotate('+90*d+' 12 12)"/></svg>';
  button.onclick=()=>move(d);
  $('.arrows').append(button);
  return button;
});

function theme() {
  document.documentElement.classList.toggle('light',save.light);
  document.documentElement.classList.toggle('quiet',save.quiet);
  $('meta[name=theme-color]').content = save.light ? '#fff9f0' : '#1d223b';
}
function drawBoard() {
  const g=game.board;
  board.setAttribute('viewBox',[-10,-10,100*g.n+20,100*g.n+20].join(' '));
  $('#tiles').innerHTML=g.cells.map(i=>{
    const x=(i%g.n)*100+50, y=Math.floor(i/g.n)*100+50;
    const tile=fill=>'<rect x="-46.4" y="-46.4" width="92.8" height="92.8" rx="13" fill="'+fill+'"/>';
    let art;
    if (g.rock[i]) art=tile('url(#stripe)');
    else {
      art=tile('var(--lip)')+'<g transform="translate(0 1)">'+tile('var(--tile)')+'</g>';
      if (i===a(g.goal) || i===b(g.goal)) {
        const round=i===a(g.goal);
        art+='<g color="var(--'+(round?'sun':'sea')+')"><g fill="currentColor" fill-opacity=".09" stroke="currentColor" stroke-width="4.4">'+
          (round?'<circle r="34"/>':'<use href="#gem" transform="scale(1.22)"/>')+
          '</g><use href="#spark" fill="currentColor" transform="scale(9)"/></g>';
      } else art+='<circle r="2.6" fill="var(--dot)"/>';
    }
    return '<g transform="translate('+x+' '+y+')">'+art+'</g>';
  }).join('');
}
function positions(old,d) {
  const g=game.board, s=game.state, overlap=a(s)===b(s);
  const loc=i=>'row '+(Math.floor(i/g.n)+1)+', column '+(i%g.n+1);
  const names='Circle '+loc(a(s))+', diamond '+loc(b(s))+'.';
  board.setAttribute('aria-label',g.n+' by '+g.n+'. '+names+' Circle target '+loc(a(g.goal))+
    ', diamond target '+loc(b(g.goal))+'. Walls at '+g.cells.filter(i=>g.rock[i]).map(loc).join('. '));
  const gem=diamond.firstElementChild;
  gem.setAttribute('transform',overlap?'scale(.62)':'scale(1)');
  gem.setAttribute('stroke',overlap?'var(--panel)':'none');
  gem.setAttribute('stroke-width',overlap?'6':'0');
  gem.lastElementChild.setAttribute('stroke','none');
  for (const [token,cell,dir] of [[circle,a,d],[diamond,b,d^2]]) {
    const i=cell(s), x=i%g.n*100+50, y=Math.floor(i/g.n)*100+50;
    if (old==null) token.style.transition='none';
    token.style.transform='translate('+x+'px,'+y+'px)';
    if (old!=null && !reduced() && token.animate) {
      if (d>=0 && cell(old)===i) {
        token.animate([{}, {transform:'translate('+(x+dx[dir]*8)+'px,'+(y+dy[dir]*8)+'px)'}, {}],155);
      }
      if (game.won) {
        const child=token.firstElementChild;
        child.animate([{transform:'scale(1)'},{transform:'scale(1.17)'},{transform:'scale(1)'}],
          {duration:420,delay:145,easing:'ease-out'});
      }
    }
  }
  if (old==null) {
    board.getBoundingClientRect();
    circle.style.transition=diamond.style.transition='';
  } else if (!game.won) $('#report').textContent=old===s && hint<0?'Blocked':names;
}

function message() {
  const {mode,num,path}=game.run;
  if (hint>=0) {
    const left=game.board.distance[game.state];
    return ['Move '+directions[hint],left===1?'One move to solve':left+' moves to solve from here'];
  }
  if (mode===0) switch(num) {
    case 1:return path ? ['Move '+directions[game.hint],'Land both shapes on their outlines.'] :
      ['Swipe right twice','Circle follows your swipe. Diamond moves opposite.'];
    case 2:return ['Use the edge','One shape can stop while the other keeps going.'];
    case 3:return ['Lean on a wall','Striped tiles stop a shape, too.'];
    case 4:return ['Cross paths','The shapes can share a tile and pass through.'];
    case 5:return ['Find your route','Undo freely, or tap Hint for the next move.'];
  }
  if (save.replay) return ['',modes[mode]+' · Personal best '+game.best.moves];
  if (!path) return ['','Match both shapes to their outlines'];
  if (a(game.state)===a(game.board.goal)) return ['','Circle aligned'];
  if (b(game.state)===b(game.board.goal)) return ['','Diamond aligned'];
  return ['',Array.from(path.slice(-7),d=>'←↑→↓'[d]).join('  ')];
}

function refresh(old=null,d=-1) {
  const {mode,num}=game.run, win=game.won;
  const back=isToday();
  $('#daily span').textContent=back?'Back':'Daily';
  $('#daily use').setAttribute('href',back?'#back':'#calendar');
  $('#daily').setAttribute('aria-label',back?'Back to '+modes[save.previous]:'Daily puzzle');
  $('#mode span').textContent='Mode · '+(save.replay?'Replay':modes[mode]);
  $('h1').textContent=mode===4?dateText(num):'Puzzle '+String(num).padStart(2,'0');
  $('h1').classList.toggle('long',num>999 && mode!==4);
  $('#moves').textContent=game.moves;
  $('#optimal').textContent=game.board.optimal;
  $('#undo').disabled=$('#restart').disabled=!game.moves;
  $('#actions').hidden=win;
  $('#success').hidden=!win;
  const random=$('#random');
  random.hidden=!game.canShuffle;
  const tools=$(win?'.finish-tools':'.tools');
  if (random.parentElement!==tools) tools.insertBefore(random,win?null:$('#hint'));
  arrows.forEach((button,i)=>button.classList.toggle('active',hint===i));
  $('#lead').classList.toggle('stars',win);
  if (win) {
    $('#lead').innerHTML=[1,2,3].map(i=>'<svg viewBox="-1 -1 2 2" aria-hidden="true" style="color:var(--'+
      (i<=game.stars?'sun':'dot')+')"><use href="#spark"/></svg>').join('');
    $('#detail').textContent=['','Solved','Well played','Perfect'][game.stars];
    $('#report').textContent='Solved in '+game.moves+' moves. '+game.stars+' of 3 stars.';
    $('#next').textContent=save.replay?'Return to game':mode===4?'Back to '+modes[save.previous]:'Next puzzle';
  } else {
    const [lead,detail]=message();
    $('#lead').textContent=lead;
    $('#detail').textContent=detail;
  }
  if (old==null) {
    if (!win) $('#report').textContent='';
    drawBoard();
  }
  positions(old,d);
}

let audio;
function feedback(type) {
  if (save.haptics && navigator.vibrate) {
    try { navigator.vibrate(type===2?35:9); } catch { /* Vibration may be restricted. */ }
  }
  if (!save.sound) return;
  try {
    audio ||= new (window.AudioContext || window.webkitAudioContext)();
    if (audio.state==='suspended') audio.resume().catch(()=>{});
    // Same note frequencies, attacks, second harmonic and decay as tones.py.
    const notes=[[[0,523.25],[.016,784]],[[0,196]],[[0,523.25],[.085,659.25],[.17,784],[.26,1046.5]]][type];
    for (const [delay,hz] of notes) for (const multiple of [1,2]) {
      const start=audio.currentTime+delay, duration=[.16,.095,.94][type]-delay;
      const tone=audio.createOscillator(), env=audio.createGain();
      tone.frequency.value=hz*multiple;
      env.gain.setValueAtTime(0,start);
      env.gain.linearRampToValueAtTime(multiple===1?.18:.029,start+.006);
      env.gain.setTargetAtTime(0,start+.006,duration/7);
      tone.connect(env).connect(audio.destination);
      tone.start(start);
      tone.stop(start+duration);
    }
  } catch { /* Audio is optional on restricted browsers. */ }
}
function move(d) {
  if (game.won || dialog.open) return;
  const old=game.state, moved=game.move(d);
  hint=-1;
  if (game.won) lastWin=performance.now();
  refresh(old,d);
  feedback(!moved?1:game.won?2:0);
}
function change() {
  dialog.close();
  hint=-1;
  refresh();
}
function undo(restart=false) {
  const old=game.state;
  game.undo(restart);
  hint=-1;
  refresh(restart?null:old);
}
$('#undo').onclick=()=>undo();
$('#restart').onclick=()=>undo(true);
$('#random').onclick=()=>{
  if (game.won && performance.now()-lastWin<230) return;
  if (game.shuffle()) {
    change();
    $('#report').textContent=modes[game.run.mode]+' puzzle '+game.run.num+'. '+board.getAttribute('aria-label');
  }
};
$('#hint').onclick=()=>{hint=game.hint;refresh(game.state);};
$('#next').onclick=()=>{if (performance.now()-lastWin>230) { game.next();change(); }};
$('#retry').onclick=()=>{if (performance.now()-lastWin>230) undo(true);};
$('#daily').onclick=()=>{game.change(isToday()?save.previous:4);change();};
$('#mode').onclick=chooseMode;
$('#settings').onclick=settings;
$('#close').onclick=()=>dialog.close();
dialog.addEventListener('click',e=>{
  if (e.target!==dialog) return;
  const r=dialog.getBoundingClientRect();
  if (e.clientX<r.left || e.clientX>r.right || e.clientY<r.top || e.clientY>r.bottom) dialog.close();
});

let drag;
board.onpointerdown=e=>{
  if (!e.isPrimary || e.button!==0) return;
  drag={x:e.clientX,y:e.clientY,id:e.pointerId};
  board.setPointerCapture(e.pointerId);
};
board.onpointermove=board.onpointerup=e=>{
  if (drag?.id!==e.pointerId) return;
  const x=e.clientX-drag.x,y=e.clientY-drag.y;
  if (Math.max(Math.abs(x),Math.abs(y))>=22) {
    drag=null;
    move(Math.abs(x)>Math.abs(y)?(x>0?2:0):(y>0?3:1));
  }
  if (e.type==='pointerup') drag=null;
};
board.onlostpointercapture=board.onpointercancel=()=>{drag=null;};
window.addEventListener('keydown',e=>{
  if (dialog.open || e.ctrlKey || e.altKey || e.metaKey) return;
  const key=e.key.toLowerCase();
  const d=['arrowleft','arrowup','arrowright','arrowdown','a','w','d','s'].indexOf(key);
  if (d>=0) {e.preventDefault();move(d%4);}
  if (!game.won && key==='z') undo();
  if (!game.won && key==='h') $('#hint').click();
  if (game.won && key==='enter' && document.activeElement===document.body) $('#next').click();
});
document.addEventListener('visibilitychange',()=>{
  if (!document.hidden && game.run.mode===4) refresh();
});

function sheet(title) {
  $('#heading').textContent=title;
  options.replaceChildren();
  if (!dialog.open) dialog.showModal();
  dialog.scrollTop=0;
  $('#close').focus({preventScroll:true});
}
function element(tag,text,action) {
  const node=document.createElement(tag);
  node.textContent=text;
  if (action) node.onclick=action;
  options.append(node);
  return node;
}
function row(label,action) { return element('button',label,action); }
function para(text) { element('p',text); }

function chooseMode() {
  sheet('Game mode');
  if (save.replay) row('Return to '+modes[save.mode],()=>{game.next();change();});
  const details=['Learn and progress','4 × 4 – 5 × 5','5 × 5 – 6 × 6','7 × 7 – 8 × 8'];
  modes.forEach((mode,i)=>{
    const text=i===4 ? dateText(today(),true) : 'Puzzle '+save.runs[i].num+'\n'+details[i];
    const button=row(mode+'   ·   '+text,()=>{game.change(i);change();});
    if (!save.replay && save.mode===i) button.className='selected';
    if (!i) row('Choose level or restart Journey',levels);
  });
  row('History & statistics',()=>historyPage());
  para('Each path saves your place. Switch whenever you like.');
}
function levels() {
  sheet('Journey levels');
  para('Each number always gives you the same board. You can return to unfinished levels anytime.');
  const form=element('form','');
  const input=document.createElement('input');
  input.setAttribute('aria-label','Journey level number');
  input.inputMode='numeric';
  input.pattern='[0-9]+';
  input.required=true;
  input.value=save.runs[0].num;
  input.onfocus=()=>input.select();
  input.oninput=()=>input.setCustomValidity('');
  const play=document.createElement('button');
  play.className='primary';
  play.textContent='Play level';
  form.append(input,play);
  form.onsubmit=e=>{
    e.preventDefault();
    if (!validLevel(+input.value)) {
      input.setCustomValidity('Enter a level from 1 to 2147483646.');
      input.reportValidity();
      return;
    }
    game.journey(+input.value);
    change();
  };
  row('Restart Journey',()=>{
    sheet('Restart Journey?');
    para('Return to level 1 and clear unfinished Journey moves. Keep all your stars, best scores and other game modes.');
    row('Restart at level 1',()=>{game.journey(1,true);change();});
    row('Cancel',levels);
  });
  if (Object.keys(save.paused).length) para('Continue a level');
  for (const [num,path] of Object.entries(save.paused)) {
    row('Level '+num+' · '+path.length+' moves',()=>{game.journey(+num);change();});
  }
}
function settings() {
  sheet('Settings');
  row('History & statistics',()=>historyPage());
  row('How to play',help);
  row('Journey levels & restart',levels);
  for (const [key,label] of [['light','Light theme'],['sound','Sound'],['haptics','Haptics'],['quiet','Reduce motion']]) {
    const toggle=row(label,()=>{
      save[key]=!save[key];
      toggle.setAttribute('aria-checked',save[key]);
      theme();
      game.persist();
    });
    toggle.setAttribute('role','switch');
    toggle.setAttribute('aria-checked',save[key]);
    if (key==='haptics' && !navigator.vibrate) {
      toggle.disabled=true;
      toggle.textContent='Haptics unavailable';
      toggle.setAttribute('aria-checked','false');
    }
  }
  element('a','Privacy policy').href='privacy.html';
  element('a','Source on GitHub').href='https://github.com/code-phreak/tandrift';
  para(game.temporary?'Storage unavailable. Progress lasts for this session only.':'Progress stays in this browser. Android saves are separate.');
}
function help() {
  sheet('How to play');
  para('Swipe the board or use the arrows. The circle moves one tile in that direction. The diamond moves the opposite way.');
  para('Edges and striped tiles stop each shape separately. The shapes can pass through each other. Bring both to their matching outlines at the same time.');
  para('Match the optimal move count for three stars. A close finish earns two, and every solution earns at least one. Hint shows the next move from your current position.');
  para('Use Mode to pick a Journey level or change difficulty. In Gentle, Focus and Expert, Random skips to a new puzzle at the same difficulty. Daily opens today’s puzzle. Tap Back to return.');
  para('Keyboard shortcuts · Arrow keys or WASD to move, Z to undo, H for a hint.');
  row('Settings',settings);
}
function historyPage(page=0) {
  sheet('Your puzzles');
  const items=Object.entries(save.best).reverse();
  let perfect=0, daily=0, total=0;
  for (const [id,r] of items) {
    const stars=rating(r.moves,r.optimal);
    if (stars===3) perfect++;
    if (id.startsWith('4:')) daily++;
    total+=stars;
  }
  para(items.length+' solved · '+perfect+' perfect · '+daily+' daily · '+total+' stars');
  para(items.length?'Tap a puzzle to replay it. Your best result stays saved.':'Solved puzzles will appear here for replay.');
  if (page) row('Newer',()=>historyPage(page-1));
  for (const [id,r] of items.slice(12*page,12*page+12)) {
    const [mode,num]=id.split(':').map(Number);
    const label=modes[mode]+' '+(mode===4?dateText(num,true):num);
    const stars=rating(r.moves,r.optimal);
    const button=row(label+'   '+'★'.repeat(stars)+'\n'+r.moves+' moves · '+r.optimal+' optimal',()=>{
      game.replay(id);
      change();
    });
    button.setAttribute('aria-label','Replay '+label+', '+stars+' stars, '+r.moves+' moves');
  }
  if (items.length>12*(page+1)) row('Older',()=>historyPage(page+1));
  row('Choose puzzles',chooseMode);
}

theme();
refresh();
if ('serviceWorker' in navigator) navigator.serviceWorker.register('./sw.js').catch(()=>{});
