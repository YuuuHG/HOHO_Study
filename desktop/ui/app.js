import { TYPES, options, correctIndices, canGrade, grade, answerLabel, validateState, filtered, ensureRound, startRound, submit, startExam, finishExam, localDate, examDetails, scoreLabel, points, appendQuestions } from '../core.mjs';
import { beforeRender, afterRender } from './build/motion.js';
import { bankNames, switchBank, createBank, renameBank, deleteBank, moveMonth, dueReminder, reminderTime } from '../study.mjs';
import { escape, button, selectedAttr, bankLabel, selector, calendar, observeBankNames, planForm, editPlan, reminderForm } from './study.js';
import { openLesson } from './lessons.js';

const root = document.querySelector('#app');
const icons = {
  home: '<path d="m3 10 9-7 9 7v10H3z"/><path d="M9 20v-7h6v7"/>',
  practice: '<path d="M4 4h6a3 3 0 0 1 3 3v14a5 5 0 0 0-5-2H4zM20 4h-4a3 3 0 0 0-3 3v14a5 5 0 0 1 5-2h2z"/>',
  review: '<path d="M6 3h12v19l-6-4-6 4z"/>',
  exam: '<rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V2h6v2M8 10h8M8 14h6M8 18h3"/>',
  settings: '<path d="m10 3-1 3-3 1-3 3 2 2-1 4 4 1 2 4 3-2 4 1 1-4 3-2-2-3 1-4-4-1-2-3z"/><circle cx="12" cy="12" r="3"/>',
  arrow: '<path d="M5 12h14m-6-6 6 6-6 6"/>',
  check: '<path d="m5 12 4 4L19 6"/>',
  star: '<path d="m12 3 3 6 7 1-5 5 1 7-6-3-6 3 1-7-5-5 7-1z"/>',
};
const icon = name => `<svg viewBox="0 0 24 24" aria-hidden="true">${icons[name] || icons.practice}</svg>`;
let selectedDate = null, calendarAll = false, missedOnly = false;
let lastDay = localDate();
let state;
let edition;
let saveQueue = Promise.resolve();
let saveFailed = false;
let currentView = '';
let toastTimer;
const titles = { home: '学习总览', practice: '练习', review: '复习', exam: '模拟考试', settings: '设置与数据' };

function toast(text) {
  const element = document.querySelector('#toast');
  element.textContent = text; element.classList.add('visible');
  clearTimeout(toastTimer); toastTimer = setTimeout(() => element.classList.remove('visible'), 4200);
}
function save() {
  const snapshot = structuredClone(state);
  const label = document.querySelector('.saved');
  if (label) label.textContent = '正在保存…';
  saveQueue = saveQueue.then(() => window.hoho.save(snapshot)).then(() => {
    saveFailed = false;
    const status = document.querySelector('.saved'); if (status) status.textContent = '已保存到本地';
  }).catch(error => {
    saveFailed = true;
    const status = document.querySelector('.saved'); if (status) status.textContent = '保存失败，请导出备份';
    toast(`保存失败：${error.message}。请检查文件夹权限并立即导出备份。`);
  });
  return saveQueue;
}
function confirm(title, message) {
  return new Promise(resolve => {
    const dialog = document.querySelector('#confirm');
    document.querySelector('#confirm-title').textContent = title;
    document.querySelector('#confirm-text').textContent = message;
    const finish = result => { dialog.close(); resolve(result); };
    document.querySelector('#cancel-dialog').onclick = () => finish(false);
    document.querySelector('#accept-dialog').onclick = () => finish(true);
    dialog.oncancel = () => resolve(false);
    dialog.showModal();
  });
}
function applyTheme() {
  const mode = state.settings.themeMode;
  document.documentElement.dataset.theme = mode === 'DARK' || (mode === 'SYSTEM' && matchMedia('(prefers-color-scheme: dark)').matches) ? 'dark' : 'light';
  document.documentElement.style.setProperty('--scale', Math.max(.9, Math.min(1.35, state.settings.fontScale || 1)));
}
function rowsForBank() { return state.questions.filter(q => q.bank === state.ui.bank); }
function questionById(id) { return state.questions.find(q => q.id === Number(id)); }
function getQuestionContext() {
  const tab = state.ui.tab;
  let session;
  if (tab === 'practice') session = ensureRound(state);
  else if (tab === 'review') session = state.ui.review;
  else if (tab === 'exam') session = state.ui.exam;
  if (!session || !session.ids.length) return null;
  session.index = Math.max(0, Math.min(session.index, session.ids.length - 1));
  const q = questionById(session.ids[session.index]);
  if (!q) return null;
  session.answers ||= {};
  session.answers[q.id] ||= { selected: [], submitted: false, reveal: false };
  return { q, session, answer: session.answers[q.id], mode: tab };
}
function categorySelect() {
  const categories = [...new Set(rowsForBank().map(q => q.category))].sort();
  return `<select id="category" aria-label="题目分类"><option value="">全部分类</option>${categories.map(c => `<option value="${escape(c)}"${selectedAttr(c === state.ui.category)}>${escape(c)}</option>`).join('')}</select>`;
}
function shell(content, questionMode = false) {

  return `<div class="app-shell">
    <aside class="sidebar"><div class="brand"><span class="brand-mark">H</span><div><strong>HOHO</strong><small>DESKTOP · ${edition.installed ? 'WINDOWS' : 'PORTABLE'}</small></div></div>
      <nav class="nav" aria-label="主导航">${Object.entries(titles).map(([key, title]) => button(`${icon(key)}<span>${title}</span>`, `tab:${key}`, state.ui.tab === key ? 'active' : '')).join('')}</nav>
      <div class="sidebar-bottom"><span class="online-dot"></span>完全离线 · 本地存储<br>${edition.installed ? '数据保存在当前用户目录' : '数据随程序文件夹携带'}<br>Windows ${edition.installed ? '安装版' : '便携版'} ${escape(edition.version)}</div></aside>
    <section class="workspace"><header class="topbar"><span class="breadcrumb">HOHO / ${titles[state.ui.tab]}</span><div class="topbar-right"><span class="saved">${saveFailed ? '保存失败，请导出备份' : '已保存到本地'}</span>${selector(state)}</div></header>
    <main class="content ${questionMode ? 'question-mode' : ''}" id="main-content">${content}</main></section></div>`;
}
function header(title, subtitle, actions = '') {
  return `<div class="page-heading"><div><h1>${title}</h1>${subtitle ? `<p>${subtitle}</p>` : ''}</div><div class="actions">${actions}</div></div>`;
}
function empty(title, message) { return `<div class="empty"><h2>${title}</h2><p>${message}</p></div>`; }
function home() {
  const questions = rowsForBank();
  const days = state.studyDays.filter(d => d.bank === state.ui.bank);
  const totals = rows => rows.reduce((acc,q) => [acc[0] + (q.answeredCount || 0), acc[1] + (q.correctCount || 0)], [0,0]);
  const daily = totals(days), stored = totals(questions);
  const [answered,correct] = daily[0] >= stored[0] ? daily : stored;
  const today = localDate();
  const todayCount = days.find(d=>d.dateKey === today)?.answeredCount || 0;
  const errors = questions.filter(q => q.isError);
  const unmastered = errors.filter(q => !q.isMastered).length;
  const accuracy = answered ? Math.floor(correct * 100 / answered) : 0;
  const round = state.ui.round;
  const resume = round?.ids.length ? `第 ${round.index+1} / ${round.ids.length} 题 · ${round.order==='random'?'随机练习':'顺序练习'}` : `共 ${questions.length} 道题`;
  return `<section class="hero">
      <div class="resume"><h1>${bankLabel(state.ui.bank)}</h1><p>${questions.length?resume:'还没有题目，导入后即可开始学习'}</p></div>
      <div class="actions">${questions.length ? button('继续练习 '+icon('arrow'),'tab:practice','primary icon') + button('回顾错题','tab:review') : button('导入题目','append','primary') + button('新建题库','create-bank')}</div>
    </section>
    <div class="stat-grid">
      <div class="stat"><span>本库今日</span><strong aria-label="${todayCount} 题"><b data-figure aria-hidden="true">${todayCount}</b><small aria-hidden="true"> 题</small></strong></div>
      <div class="stat"><span>累计作答</span><strong aria-label="${answered} 次"><b data-figure aria-hidden="true">${answered}</b><small aria-hidden="true"> 次</small></strong></div>
      <div class="stat"><span>作答正确率</span><strong aria-label="${answered?accuracy+'%':'暂无作答'}"><b data-counter aria-hidden="true">${answered?accuracy:'—'}</b><small aria-hidden="true">${answered?'%':''}</small></strong></div>
      <div class="stat"><span>历史错题 / 待巩固</span><strong>${errors.length}<small> / ${unmastered}</small></strong></div>
    </div>
    ${calendar(state, selectedDate && selectedDate < today ? selectedDate : today, calendarAll)}
    ${state.migration ? `<p class="migration-note">已迁移手机记录 · ${escape(state.migration.importedAt || '')} · 此后两端独立保存，可在设置中交换备份。</p>` : ''}`;
}
function practice() {
  const session = ensureRound(state);
  if (!session.ids.length) return header('练习', '当前分类下没有题目。', categorySelect()) + empty('暂时没有题目', '请选择其他分类或在设置中导入题库。');
  return `<div class="toolbar"><h2>练习</h2><div class="segmented">${button('顺序', 'order:sequential', state.ui.order === 'sequential' ? 'active' : '')}${button('随机', 'order:random', state.ui.order === 'random' ? 'active' : '')}</div><span class="spacer"></span>${categorySelect()}${button('重新开始', 'reset-round', 'secondary small')}</div>${questionView(getQuestionContext())}`;
}
function questionView(context) {
  if (!context) return empty('题目不存在', '请返回列表重新选择。');
  const { q, session, answer, mode } = context;
  const examMode = mode === 'exam';
  const revealed = examMode ? session.finished : answer.submitted || answer.reveal;
  const selected = answer.selected || [];
  const indices = correctIndices(q);
  const disabled = !canGrade(q) || (!examMode && answer.submitted) || (examMode && session.finished);
  const number = session.index + 1;
  const title = mode === 'practice' ? `第 ${number} / ${session.ids.length} 题` : `${mode === 'review' ? '错题 / 收藏回顾' : '模拟考试'} · ${number} / ${session.ids.length}`;
  const back = mode === 'review' ? button('← 返回列表', 'review-back', 'quiet small') : '';
  const correct = revealed && grade(q, selected);
  const badge = correct ? `<span class="answer-check" aria-hidden="true"><span>${icon('check')}</span><span class="player"></span></span>` : '';
  const lesson = revealed && /正弦波|正弦交流|相位差|正弦信号/.test(`${q.text} ${q.explanation}`)
    ? button('看演示 · 正弦波与相位', 'video:sine', 'secondary small lesson-link') : '';
  return `<div class="question-top"><div class="actions">${back}<h1>${title}</h1></div><div class="actions">${examMode && !session.finished ? '<span class="timer" id="timer"></span>' : ''}${button(`${icon('star')} ${q.isFavorite ? '已收藏' : '收藏'}`, 'favorite', 'quiet small icon')}</div></div>
    <div class="progress"><div class="progress-fill" data-progress="${number / session.ids.length * 100}"></div></div>
    <div class="reader" id="reader"><div class="actions"><span class="tag">${TYPES[q.type]}</span>${examMode && session.weights?`<span>${points(session.weights[q.type])} 分</span>`:''}<span class="muted">${escape(q.category)}</span><span class="spacer"></span><span class="question-count">原题 ID ${q.id}</span></div>
    ${q.needsReview || !canGrade(q) ? '<p class="warning">此题题源待核对，请谨慎参考答案。无效答案不参与判分。</p>' : ''}
    <div class="stem">${escape(q.text)}</div><div class="options" role="group" aria-label="题目选项">${options(q).map((option, i) => {
      const markCorrect = revealed && canGrade(q) && indices.includes(i);
      const markWrong = revealed && selected.includes(i) && !indices.includes(i);
      return `<button class="option${markCorrect ? ' correct' : ''}${markWrong ? ' wrong' : ''}" data-action="pick:${i}" role="${q.type === 'multiple' ? 'checkbox' : 'radio'}" aria-checked="${selected.includes(i)}" ${disabled ? 'disabled' : ''}><span class="letter">${String.fromCharCode(65 + i)}</span><span class="option-text">${escape(option)}</span>${markCorrect ? icon('check') : ''}</button>`;
    }).join('')}</div>
    ${revealed ? `<section class="answer-panel" id="answer-panel">${answer.submitted || (examMode && session.finished) ? `<p class="result ${correct ? 'good' : 'bad'}">${badge}${!canGrade(q) ? '答案待核对' : correct ? '回答正确' : '回答错误'} · 你的答案：${selected.length ? selected.map(i => String.fromCharCode(65 + i)).join('、') : '未作答'}</p>` : ''}<h3>参考答案</h3><p class="prewrap">${escape(answerLabel(q))}</p><h3 class="explanation">解析</h3><p class="prewrap">${escape(q.explanation || '这道题暂时没有解析。')}</p>${q.explanation?button('完整解析','explain','secondary small explanation-link'):''}${lesson}${mode === 'review' ? `<p class="muted">${answer.previewed ? '已提前查看答案，本次不更新掌握状态。' : '答对标记已掌握；历史错题和错误次数保留。'}</p>` : ''}</section>` : ''}</div>
    <footer class="question-footer"><span class="keyboard-hint">数字键选择选项 · Enter 确认<br>← / → 切换题目</span><span class="spacer"></span>
    ${!examMode && answer.submitted ? button('重新作答', 'retry', 'quiet small') : ''}
    ${!examMode && !answer.submitted && q.type === 'multiple' && canGrade(q) ? button('确认答案', 'submit', 'primary', !selected.length ? 'disabled' : '') : ''}
    ${!examMode && !answer.submitted ? button('查看答案', 'reveal', 'quiet small') : ''}
    ${button('上一题', 'previous', 'secondary', session.index === 0 ? 'disabled' : '')}
    ${button(number === session.ids.length ? (mode === 'review' ? '完成回顾' : examMode ? (session.finished ? '考试总览' : '交卷') : '完成本轮') : '下一题', 'next', 'primary')}
    </footer>`;
}
function reviewFilter() {
  const mode = state.ui.reviewMode;
  return !mode || mode === 'errors' && state.ui.unmastered !== false ? 'pending' : mode;
}
function reviewRows() {
  const mode = reviewFilter();
  const list = filtered(state, {errors:mode !== 'favorites', favorites:mode === 'favorites',
    unmastered:mode === 'pending', category:'', search:state.ui.search || ''}).filter(q => mode!=='mastered' || q.isMastered);
  return state.ui.frequent && mode!=='favorites' ? list.sort((a,b)=>b.errorCount-a.errorCount || a.id-b.id) : list;
}
function review() {
  if (state.ui.review) return questionView(getQuestionContext());
  const mode = reviewFilter();
  const all = rowsForBank();
  const errors = all.filter(q => q.isError);
  const mastered = errors.filter(q=>q.isMastered).length;
  const questions = reviewRows();
  const tabs = [['pending','待巩固',errors.length-mastered],['mastered','已掌握',mastered],['errors','全部错题',errors.length],['favorites','收藏',all.filter(q => q.isFavorite).length]];
  const byCount = state.ui.frequent && mode!=='favorites';
  return `${header('复习', '', errors.length?button('重置错题','reset-errors','secondary small'):'')}
    <div class="toolbar review-toolbar"><div class="segmented">${tabs.map(([value,title,count]) => button(title+' '+count, 'review-mode:'+value, mode===value?'active':'', `aria-pressed="${mode===value}"`)).join('')}</div>
      <span class="spacer"></span>${mode!=='favorites' ? button('高频优先','review-frequency', byCount?'secondary ink small':'quiet small',`aria-pressed="${!!byCount}"`) : ''}</div>
    <div class="list-summary"><input type="search" id="search" placeholder="搜索题目、分类或选项" aria-label="搜索题目、分类或选项" value="${escape(state.ui.search)}">
      ${questions.length ? button((byCount?'按高频回顾':'按顺序回顾')+' · '+questions.length+' 道', 'review-start', 'primary') : ''}</div>
    ${questions.length ? `<div class="question-list">${questions.map((q, i) => `<button class="question-row" data-action="review-open:${q.id}"><span class="row-number">${i + 1}</span><span class="row-main"><p>${escape(q.text)}</p><small>${escape(q.category)} · ${TYPES[q.type]} · 原题 ID ${q.id}</small></span><span class="row-state">${mode === 'favorites' ? '已收藏' : q.isMastered ? '已掌握' : `历史错 ${q.errorCount} 次`}</span>${icon('arrow')}</button>`).join('')}</div>` : empty('当前没有符合条件的题目', '可切换分组或清除搜索条件。')}`;
}
function beginReview(id) {
  const questions = reviewRows();
  if (!questions.length) return;
  state.ui.reviewListScroll = document.querySelector('.content')?.scrollTop || 0;
  state.ui.review = { ids: questions.map(q => q.id), index: Math.max(0, questions.findIndex(q => q.id === Number(id))), answers: {} };
}
function exam() {
  if (state.ui.historyResultId != null) {
    const result = state.examResults.find(x => x.id === state.ui.historyResultId);
    if (!result) { state.ui.historyResultId = null; return exam(); }
    const details = examDetails(result);
    const incorrect = details.filter(q=>!q.isCorrect);
    return `${header('考试复盘', `${scoreLabel(result, details)} · ${result.correctAnswers} / ${result.totalQuestions} 题正确 · ${escape(new Date(result.date).toLocaleString('zh-CN'))}`, button('返回考试', 'exam-history-back'))}
    ${details.length ? `<div class="segmented">${button('全部 '+details.length,'summary:all',!missedOnly?'active':'')}${button('错题与未答 '+incorrect.length,'summary:missed',missedOnly?'active':'')}</div>
    ${details.map((q,i)=> missedOnly && q.isCorrect ? '' : `<section class="settings-section"><h3>${i+1}. ${escape(q.text)}</h3>
    <p class="${q.isCorrect?'good':'bad'}">${q.isCorrect?'回答正确':q.selectedAnswers?.length?'回答错误':'未作答'}${q.pointsHundredths?' · '+points(q.pointsHundredths)+' 分':''} · 你的答案：${escape((q.selectedAnswers || []).join('；') || '未作答')}</p>
    <p class="prewrap">${escape((q.options || []).map((x,n) => `${String.fromCharCode(65+n)}. ${x}`).join('\n'))}</p>
    <p class="prewrap">参考答案：${escape(q.options?.length && q.correctAnswer ? answerLabel(q) : q.correctAnswer)}\n解析：${escape(q.explanation || '这道题暂时没有解析。')}</p>
    ${q.explanation?button('完整解析','explain:'+i,'secondary small explanation-link'):''}</section>`).join('')}
    ${missedOnly&&!incorrect.length?empty('全部答对','这份试卷没有错题或未答题。'):''}`:empty('这次考试没有逐题快照','历史总分记录已保留。')}`;
  }
  const session = state.ui.exam;
  if (session && !session.finished) return `<div class="toolbar"><h2>模拟考试</h2><span class="muted">答案暂不揭晓，交卷后统一复盘</span><span class="spacer"></span>${button('交卷', 'exam-finish', 'secondary small')}</div>${questionView(getQuestionContext())}`;
  const history = state.examResults.filter(x => x.bank === state.ui.bank).sort((a, b) => b.date - a.date);
  return `${header('模拟考试', '按题型随机抽题，计时结束自动交卷。')}
    ${session?.finished && history.length ? `<div class="notice">本次得分 <strong>${scoreLabel(history[0])}</strong> · 答对 <strong aria-label="${session.correct} / ${session.ids.length}"><b data-counter aria-hidden="true">${session.correct}</b><span aria-hidden="true"> / ${session.ids.length}</span></strong> 题。</div>` : ''}
    ${planForm(state)}
    <div class="section-title"><h2>考试记录</h2><span class="muted">${history.length} 次</span></div>${history.length ? history.map(result => `<div class="history-row"><div><strong>${scoreLabel(result)}</strong><p class="muted">${escape(new Date(result.date).toLocaleString('zh-CN'))} · ${Math.round(result.durationSeconds / 60)} 分钟</p></div><strong>${result.correctAnswers} / ${result.totalQuestions}</strong>${button('逐题复盘', `exam-result:${result.id}`, 'secondary small')}</div>`).join('') : empty('还没有考试记录', '完成一次考试后，成绩和逐题作答将保存在这里。')}`;
}
function settings() {
  return `${header('设置与数据', '离线学习，数据由你掌握。')}
    <section class="settings-section"><h2>外观与阅读</h2><div class="setting-row"><div><h3>主题</h3><p>浅色、深色或跟随 Windows 系统设置。</p></div><select id="theme" aria-label="主题"><option value="SYSTEM"${selectedAttr(state.settings.themeMode === 'SYSTEM')}>跟随系统</option><option value="LIGHT"${selectedAttr(state.settings.themeMode === 'LIGHT')}>浅色</option><option value="DARK"${selectedAttr(state.settings.themeMode === 'DARK')}>深色</option></select></div><div class="setting-row"><div><h3>文字大小</h3><p>长题可滚动完整阅读，不截断题干与选项。</p></div><select id="font" aria-label="文字大小">${[1, 1.1, 1.2, 1.3].map(n => `<option value="${n}"${selectedAttr(n === state.settings.fontScale)}>${Math.round(n * 100)}%</option>`).join('')}</select></div>
      <div class="setting-row"><div><h3><label for="motion-enabled">界面动效</label></h3><p id="motion-hint"></p></div><input id="motion-enabled" aria-describedby="motion-hint" type="checkbox"${state.ui.motionEnabled !== false ? ' checked' : ''}></div>
      <div id="motion-preferences"></div>
    </section>
    <section class="settings-section"><h2>题库管理</h2>
      <div class="setting-row"><div class="current-bank"><h3>${bankLabel(state.ui.bank)}</h3><p>${rowsForBank().length} 道题 · 共 ${bankNames(state).length} 个题库</p></div>
        <div class="actions">${button('重命名','rename-bank')}${button('新建题库','create-bank','primary')}</div></div>
      <div class="setting-row"><div><h3>导入到当前题库</h3><p>支持 JSON、TXT 和 Markdown。只追加题目，不覆盖已有记录。</p></div>${button('选择题目文件','append')}</div>
      ${state.questions.some(q=>q.bank!==state.ui.bank)?`<div class="setting-row"><div><h3>删除当前题库</h3><p>同时删除本库进度、错题和考试记录。</p></div>${button('删除当前题库','delete-bank','secondary small')}</div>`:''}
    </section>
    ${reminderForm(state.settings)}
    <section class="settings-section"><h2>离线学习视频</h2>
      <div class="setting-row"><div><h3>HOHO 电脑版使用演示</h3><p>从学习总览出发，体验练习、模拟考试和错题回顾。</p></div>${button('查看演示', 'video:guide')}</div>
    </section>
    <section class="settings-section"><h2>备份与手动同步</h2><div class="setting-row"><div><h3>导出完整备份</h3><p>包含所有题库、错题、收藏、掌握状态、学习统计与考试记录，可通过安卓版“恢复备份”导入。</p></div>${button('导出完整备份', 'export-all')}</div><div class="setting-row"><div><h3>导出错题</h3><p>只导出历史错题，含选项、答案、解析和错误次数。</p></div>${button('导出错题', 'export-errors')}</div><div class="setting-row"><div><h3>导入手机备份</h3><p>从手机设置导出 JSON 后在此导入。导入为完整替换，并先保留电脑版原数据快照；不自动合并或覆盖手机。</p></div>${button('选择备份文件', 'import')}</div></section>
    <section class="settings-section"><h2>${edition.installed ? '本地存储' : '便携存储'}</h2><div class="setting-row"><div><h3>${edition.installed ? '%LOCALAPPDATA%\\HOHO\\data' : '程序旁的 data 文件夹'}</h3><p>题目和记录保存在 hoho.json，每次保存保留上一版本 hoho.previous.json。${edition.installed ? '卸载程序会保留该目录。' : '移动或备份时，请关闭程序并复制完整文件夹，不要只复制 EXE。'}</p></div>${button('打开数据目录', 'open-data')}</div><div class="notice">本版本没有云端服务，不自动联网同步。${edition.installed ? '切换安装版和便携版时，请通过完整备份迁移记录。' : '请在普通可写文件夹中运行；不要放在 Program Files 或只读介质中。多人使用时请各自复制一份。'}</div></section>`;
}
function render({ resetScroll = false, correct = false, examCelebration = false } = {}) {
  const context = ['practice', 'review', 'exam'].includes(state.ui.tab) ? getQuestionContext() : null;
  const isQuestion = state.ui.tab === 'practice' || (state.ui.tab === 'review' && state.ui.review) || (state.ui.tab === 'exam' && state.ui.exam && !state.ui.exam.finished && state.ui.historyResultId == null);
  const key = `${state.ui.tab}:${isQuestion ? context?.q.id : state.ui.historyResultId ?? 'list'}`;
  const changed = key !== currentView;
  const questionOnly = Boolean(context && currentView.startsWith(`${state.ui.tab}:`) && root.querySelector('#reader'));
  const focusedId = root.contains(document.activeElement) ? document.activeElement.id : '';
  const oldRatio = beforeRender(root);
  const readerScroll = document.querySelector('#reader')?.scrollTop || 0;
  const contentScroll = document.querySelector('.content')?.scrollTop || 0;
  const same = key === currentView && !resetScroll;
  const content = ({ home, practice, review, exam, settings })[state.ui.tab]();
  root.innerHTML = shell(content, Boolean(isQuestion));
  applyTheme();
  const goalReached = state.ui.tab === 'home' && state.studyDays.some(day =>
    day.bank === state.ui.bank && day.dateKey === localDate() && day.answeredCount >= 30);
  afterRender(root, { changed, questionOnly: isQuestion && questionOnly, oldRatio, correct,
    motionEnabled: state.ui.motionEnabled, goalReached, examCelebration });
  observeBankNames(root);
  if (state.ui.exam && !state.ui.exam.finished) {
    for (const action of ['create-bank','rename-bank','append','delete-bank','import']) {
      const control = root.querySelector(`[data-action="${action}"]`);
      if (control) { control.disabled = true; control.title = '请先完成当前考试'; }
    }
  }
  if (state.ui.tab === 'exam') editPlan(state);
  if (focusedId) document.getElementById(focusedId)?.focus({ preventScroll: true });
  if (same) { if (document.querySelector('#reader')) document.querySelector('#reader').scrollTop = readerScroll; document.querySelector('.content').scrollTop = contentScroll; }
  if (state.ui.tab === 'review' && !state.ui.review && !same) document.querySelector('.content').scrollTop = state.ui.reviewListScroll || 0;
  currentView = key;
  updateTimer();
}
function updateTimer() {
  const exam = state.ui.exam;
  if (!exam || exam.finished) return;
  const seconds = Math.max(0, Math.ceil((exam.deadline - Date.now()) / 1000));
  const timer = document.querySelector('#timer');
  if (timer) timer.textContent = `${String(Math.floor(seconds / 60)).padStart(2, '0')}:${String(seconds % 60).padStart(2, '0')}`;
  if (seconds === 0) { submitExam(); toast('时间到，已自动交卷。'); }
}
function submitExam() {
  const percent = finishExam(state);
  if (percent === undefined) return;
  save(); render({resetScroll: true, examCelebration: percent > 90});
}
function submitCurrent() {
  const context = getQuestionContext(); if (!context) return;
  const { q, answer, mode } = context;
  if (mode === 'exam' || answer.submitted || !answer.selected.length || !canGrade(q)) return;
  answer.result = answer.previewed && mode === 'review' ? grade(q, answer.selected) : submit(state, q, answer.selected, mode);
  answer.submitted = true; answer.reveal = true;
  save(); render({ correct: answer.result === true });
  document.querySelector('#answer-panel')?.scrollIntoView({ block: 'nearest' });
}
function editBank(rename) {
  const dialog = document.querySelector('#bank-dialog');
  const input = document.querySelector('#bank-name');
  const error = document.querySelector('#bank-error');
  input.value = rename ? state.ui.bank : '';
  error.textContent = '';
  document.querySelector('#bank-title').textContent = rename?'重命名当前题库':'新建题库';
  document.querySelector('#dismiss-bank').onclick = () => dialog.close();
  input.oninput = () => { error.textContent = ''; };
  document.querySelector('#bank-form').onsubmit = e => {
    e.preventDefault();
    try {
      if (rename) renameBank(state,input.value); else createBank(state,input.value);
      calendarAll = false;
      dialog.close(); save(); render();
    } catch (err) { error.textContent = err.message; }
  };
  dialog.showModal(); input.select();
}
function pickFile() {
  const target = state.ui.bank;
  const field = document.querySelector('#bank-file');
  field.value = '';
  field.onchange = async ()=>{
    const file = field.files[0];
    if (!file) return;
    const before = state;
    try {
      const source = await file.text();
      if (before !== state) throw Error('备份已发生变化，请重新选择文件');
      const count = appendQuestions(state,source,target);
      save(); render(); toast(`已向「${target}」追加 ${count} 道题`);
    } catch (err) { toast('导入失败：'+err.message); }
  };
  field.click();
}
async function action(value) {
  const [name, arg] = value.split(':');
  if (name === 'day' || name === 'month' || name === 'today') {
    selectedDate = name === 'today' ? null : name === 'day' ? arg : moveMonth(selectedDate || localDate(),Number(arg),localDate());
    render();
    root.querySelector(`[data-action="${value}"]:not(:disabled)`)?.focus({preventScroll:true});
    return;
  }
  if (name === 'less' || name === 'more') {
    const input = root.querySelector(arg==='minutes'?'#exam-minutes':'#exam-count-'+arg);
    if (name==='more') input.stepUp(); else input.stepDown();
    editPlan(state); return;
  }
  if (name === 'explain') {
    const dialog = document.querySelector('#explanation-dialog');
    const result = state.examResults.find(e=>e.id===state.ui.historyResultId);
    const q = arg == null ? getQuestionContext()?.q : result && examDetails(result)[Number(arg)];
    if (q?.explanation) {
      const copy = dialog.querySelector('p');
      copy.textContent = q.explanation;
      dialog.showModal(); copy.scrollTop = 0;
    }
    return;
  }
  if (name === 'create-bank' || name === 'rename-bank') return editBank(name==='rename-bank');
  if (name === 'append') return pickFile();
  if (name === 'video') { openLesson(arg); return; }
  if (name === 'tab') { if (state.ui.tab === 'review' && !state.ui.review) state.ui.reviewListScroll = document.querySelector('.content').scrollTop; state.ui.tab = arg; }
  else if (name === 'order') {
    if (arg === state.ui.order) return;
    if (state.ui.round && !await confirm('切换练习顺序？', '将开始新一轮练习。累计答题、错题和收藏记录不删除。')) return;
    state.ui.order = arg; startRound(state);
  } else if (name === 'reset-round') {
    if (!await confirm('重新开始本轮练习？', '本轮答案将重新开始，随机模式会重新排列。历史错题、收藏、累计答题和正确率保留。')) return;
    startRound(state);
  } else if (name === 'delete-bank') {
    if (!await confirm('删除当前题库？',`将删除「${state.ui.bank}」的题目、错题、进度与考试记录。请先导出完整备份。`)) return;
    deleteBank(state); calendarAll = false;
  } else if (name === 'reset-errors') {
    if (!await confirm('重置本库错题？','清空本题库的错题记录、掌握状态与错误次数，保留练习进度、收藏和统计。')) return;
    for (const q of rowsForBank()) { q.isError = false; q.isMastered = false; q.errorCount = 0; }
    state.ui.reviewListScroll = 0;
  } else if (name === 'review-frequency') { state.ui.frequent = !state.ui.frequent; state.ui.reviewListScroll = 0; }
  else if (name === 'summary') { missedOnly = arg==='missed'; render({resetScroll:true}); return; }
  else if (name === 'review-mode') { state.ui.reviewMode = arg; state.ui.unmastered = false; state.ui.reviewListScroll = 0; }
  else if (name === 'review-open' || name === 'review-start') beginReview(arg);
  else if (name === 'review-back') state.ui.review = null;
  else if (name === 'pick') {
    const context = getQuestionContext(); if (!context) return;
    const { q, answer, mode, session } = context;
    if (!canGrade(q) || answer.submitted || session.finished) return;
    const i = Number(arg);
    answer.selected = q.type === 'multiple' ? (answer.selected.includes(i) ? answer.selected.filter(x => x !== i) : [...answer.selected, i]) : [i];
    if (q.type !== 'multiple' && mode !== 'exam') { submitCurrent(); return; }
  } else if (name === 'submit') { submitCurrent(); return; }
  else if (name === 'favorite') { const c = getQuestionContext(); if (c) c.q.isFavorite = !c.q.isFavorite; }
  else if (name === 'retry') { const c = getQuestionContext(); if (c) c.session.answers[c.q.id] = { selected: [], submitted: false, reveal: false }; }
  else if (name === 'reveal') { const c = getQuestionContext(); if (c) { c.answer.previewed = true; c.answer.reveal = true; } }
  else if (name === 'previous' || name === 'next') {
    const c = getQuestionContext(); if (!c) return;
    if (name === 'previous') c.session.index = Math.max(0, c.session.index - 1);
    else if (c.session.index < c.session.ids.length - 1) c.session.index++;
    else if (c.mode === 'review') state.ui.review = null;
    else if (c.mode === 'exam') { await action('exam-finish'); return; }
    else { toast('本轮已完成。可回看答案，或点击“重新开始”。'); return; }
  } else if (name === 'exam-start') {
    const plan = editPlan(state);
    if (!plan) return;
    startExam(state,plan);
  } else if (name === 'exam-finish') {
    if (!await confirm('确认交卷？', '未作答的题目将按错误计分。交卷后可查看逐题解析。')) return;
    return submitExam();
  } else if (name === 'exam-result') { missedOnly = false; state.ui.historyResultId = Number(arg); }
  else if (name === 'exam-history-back') state.ui.historyResultId = null;
  else if (name === 'export-all' || name === 'export-errors') { await saveQueue; if (await window.hoho.exportBackup(name === 'export-errors')) toast('备份导出完成。'); return; }
  else if (name === 'import') {
    await saveQueue;
    const imported = await window.hoho.importBackup();
    if (imported) { state = imported; selectedDate = null; calendarAll = false; currentView = ''; render(); toast('备份已导入，旧数据快照已保留。'); }
    return;
  } else if (name === 'open-data') { await window.hoho.openData(); return; }
  save(); render({ resetScroll: !['pick', 'favorite', 'reveal', 'retry'].includes(name) });
  if (name === 'reveal') document.querySelector('#answer-panel')?.scrollIntoView({ block: 'nearest' });
}
root.addEventListener('click', event => {
  const button = event.target.closest('button[data-action]');
  if (!button || button.disabled) return;
  action(button.dataset.action).catch(error => toast(`操作失败：${error.message}`));
});
root.addEventListener('change', async event => {
  const { id, value, checked } = event.target;
  if (id === 'bank' || id === 'calendar-bank') {
    calendarAll = id === 'calendar-bank' && !value;
    if (!calendarAll) switchBank(state, value);
    save(); render({resetScroll:id==='bank'}); return;
  }
  else if (id === 'category') { state.ui.category = value; startRound(state); }
  else if (id === 'unmastered') { state.ui.unmastered = checked; state.ui.reviewListScroll = 0; }
  else if (id === 'theme') state.settings.themeMode = value;
  else if (id === 'daily-reminder') { state.settings.dailyReminder = checked; save(); return; }
  else if (id === 'reminder-time') {
    if (!event.target.validity.valid) { event.target.value = reminderTime(state.settings); return; }
    [state.settings.reminderHour, state.settings.reminderMinute] = value.split(':').map(Number);
    save(); return;
  }
  else if (id === 'reminder-message') { state.settings.customReminderMessage = value.trim(); save(); return; }
  else if (id === 'motion-enabled') state.ui.motionEnabled = checked;
  else if (id === 'font') state.settings.fontScale = Number(value);
  else return;
  save(); render({ resetScroll: !['theme', 'font', 'motion-enabled'].includes(id) });
});
root.addEventListener('input', event => {
  if (event.target.closest('.exam-plan')) { editPlan(state); return; }
  if (event.target.id !== 'search') return;
  const position = event.target.selectionStart;
  state.ui.search = event.target.value; state.ui.reviewListScroll = 0;
  render(); const input = document.querySelector('#search'); input.focus(); input.setSelectionRange(position, position); save();
});
document.addEventListener('keydown', event => {
  if (event.altKey || event.ctrlKey || event.metaKey || ['INPUT', 'SELECT', 'TEXTAREA'].includes(document.activeElement.tagName) || document.querySelector('dialog[open]')) return;
  const context = getQuestionContext(); if (!context || !document.querySelector('#reader')) return;
  if (/^[1-9]$/.test(event.key) && Number(event.key) <= options(context.q).length) { event.preventDefault(); action(`pick:${Number(event.key) - 1}`); }
  else if (event.key === 'Enter' && document.activeElement.tagName !== 'BUTTON') { event.preventDefault(); submitCurrent(); }
  else if (event.key === 'ArrowRight' || event.key === 'ArrowLeft') { event.preventDefault(); action(event.key === 'ArrowRight' ? 'next' : 'previous'); }
});
matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => state && applyTheme());
setInterval(() => {
  if (!state) return;
  updateTimer();
  const now = new Date();
  const date = localDate(now);
  if (date !== lastDay) { lastDay = date; selectedDate = null; if (state.ui.tab === 'home') render(); }
  const message = dueReminder(state, date, now);
  if (message && !document.querySelector('dialog[open]')) {
    state.ui.reminded = date; save(); toast('HOHO · ' + message);
  }
}, 1000);
try {
  edition = await window.hoho.info();
  state = validateState(await window.hoho.load());
  if (!titles[state.ui.tab]) state.ui.tab = 'home';
  render(); save();
} catch (error) {
  root.innerHTML = `<div class="loading"><h1>无法读取学习数据</h1><p>${escape(error.message)}</p><p>现有文件未被覆盖。请保留 data 目录并从备份恢复。</p></div>`;
}
