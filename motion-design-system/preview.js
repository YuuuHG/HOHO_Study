// The workbench runs the same desktop controller and the same three offline animation assets.
import { beforeRender, afterRender } from '../desktop/ui/motion.js';
import T from './tokens.json';

const root = document.querySelector('#demo');
const enabled = document.querySelector('#enabled');
const future = document.querySelector('#sample-dialog');
let tab = 0, question = 0, answer = false, month = 6;
function paint(changed = false, questionOnly = false, correct = false, goalReached = false) {
  const oldRatio = beforeRender(root);
  root.innerHTML = '<nav class="nav">' + ['练习', '日历'].map((name,i) =>
    '<button data-action="tab" data-id="'+i+'" class="'+(i===tab?'active':'')+'">'+name+'</button>').join('') +
    '</nav><section id="main-content"></section>';
  const main = root.querySelector('#main-content');
  if (!tab) {
    main.innerHTML = `<div id="reader"><small>古诗词 · 第 ${question+1} / 2 题</small>
      <div class="rail"><div class="progress-fill" data-progress="${(question+1)*50}"></div></div>
      <h2>${question?'举头望明月':'春眠不觉晓'}</h2>
      <button class="option" aria-checked="${answer}" data-action="answer"><span class="letter">A</span>${question?'低头思故乡':'处处闻啼鸟'}</button>
      <p>${answer?'<span class="answer-check"><b>✓</b><span class="player"></span></span>回答正确':'点击诗句，体验选中与答对反馈。'}</p>
      <button data-action="next" class="primary">${question?'上一题':'下一题'}</button> <button data-action="dialog">完整解析</button></div>`;
  } else {
    main.innerHTML = `<small>学习日历</small><h2>2026 年 ${month} 月</h2>
      <div data-month="2026-0${month}"><strong><b data-counter>${month===6?36:128}</b> 题</strong><p>本月累计答题</p></div>
      <button data-action="month" class="primary">${month===6?'下个月':'上个月'}</button>`;
  }
  afterRender(root, { changed, questionOnly, oldRatio, correct, motionEnabled:enabled.checked, goalReached });
}
document.addEventListener('click',e => {
  const button = e.target.closest('button[data-action]');
  if (!button) return;
  switch (button.dataset.action) {
    case 'tab': tab = Number(button.dataset.id); return paint(true);
    case 'answer': if (!answer) { answer = true; paint(false,false,true); } return;
    case 'next': question = 1-question; answer = false; return paint(true,true);
    case 'month': month = month===6 ? 7 : 6; return paint();
    case 'dialog':
      future.querySelector('p').textContent = question ? '抬头望月，低头思乡。两个动作相互呼应，写出了游子的思念。' : '孟浩然从春日清晨的鸟鸣写起，又回想起昨夜的风雨。';
      return future.showModal();
    case 'celebrate': return paint(false,false,false,true);
  }
});
enabled.addEventListener('change', () => paint());
document.querySelector('#params').innerHTML = [
  ['按下',T.pressMs],['选中',T.optionMs],['切题',T.questionMs],['导航',T.tabMs],
  ['切月',T.calendarMs],['弹窗',T.dialogMs],['进度',T.progressMs],['数字',T.numberMs],['对勾',T.checkMs],
].map(([name,time])=>'<li>'+name+' <b>'+time+' ms</b></li>').join('');
paint(true);
