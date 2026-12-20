import { test } from 'node:test';
import assert from 'node:assert/strict';
import { fromBackup, toBackup, ensureRound, submit, appendQuestions, canGrade,
  startExam, finishExam, pools, checkPlan, examDefaults, scoreLabel, localDate } from '../core.mjs';
import { bankNames, switchBank, createBank, renameBank, deleteBank, studyMonth, moveMonth, dueReminder } from '../study.mjs';

const fixture = () => fromBackup({
  questions: [
    {bank:'甲', text:'一加一', options:['二','三'], correctAnswer:'二'},
    {bank:'甲', text:'太阳自东升起', type:'true_false', options:['对','错'], correctAnswer:'对'},
    {bank:'甲', text:'哪些是偶数？', type:'multiple', options:['2','3','4'], correctAnswer:'AC'},
    {bank:'甲', text:'答案待核对', options:['是','否'], correctAnswer:'V'},
    {bank:'乙', text:'三加一', options:['三','四'], correctAnswer:'四'}
  ],
  settings:{customBanks:['丙']},
  studyDays: [
    {bank:'甲', dateKey:'2024-02-29', answeredCount:8, correctCount:5, examCount:1},
    {bank:'乙', dateKey:'2024-02-29', answeredCount:3, correctCount:2, examCount:0},
    {bank:'甲', dateKey:'2024-02-01', answeredCount:2, correctCount:2, examCount:0}
  ]
});

test('calendar: per-bank month, all-bank daily breakdown, leap year and today boundary', () => {
  const s = fixture(), day = '2024-02-29';
  const one = studyMonth(s, day);
  assert.equal(one.count,29); assert.equal(one.offset,3); assert.equal(one.total,10);
  assert.deepEqual([...one.details],[['甲',8],['乙',3],['丙',0]]);
  assert.equal(one.dayTotal,11); assert.equal(one.active,2); assert.equal(one.exams,1);
  assert.equal(studyMonth(s,day,true).total,13);
  switchBank(s,'乙'); assert.equal(studyMonth(s,day).total,3);
  assert.equal(moveMonth('2024-03-31',-1,'2024-03-31'),day);
  assert.equal(moveMonth(day,1,'2024-03-12'),'2024-03-12');
});

test('switch, rename, delete and reload preserve the other bank and its round', () => {
  const s = fixture();
  const a = ensureRound(s);
  a.index = 1; a.answers[1] = {selected:[1],submitted:true};
  switchBank(s,'乙'); ensureRound(s); switchBank(s,'甲');
  assert.deepEqual(ensureRound(s),a);
  s.examResults.push({bank:'甲',id:1});
  renameBank(s,' 科学 ');
  assert.equal(ensureRound(s).bank,'科学');
  assert.equal(s.examResults[0].bank,'科学');
  assert.equal(studyMonth(s,'2024-02-29').details.get('科学'),8);
  assert.throws(()=>renameBank(s,'乙'));
  createBank(s,'__proto__');
  assert.equal(ensureRound(s).ids.length,0);
  const restored = fromBackup(JSON.parse(JSON.stringify(s)));
  switchBank(restored,'科学'); assert.deepEqual(ensureRound(restored),a);
  deleteBank(restored);
  assert.deepEqual(bankNames(restored),['乙','丙','__proto__']);
  assert.equal(restored.studyDays.length,1);
  assert.equal(restored.examResults.length,0);
  assert.throws(()=>deleteBank(restored),'keep the last populated bank');
  assert.throws(()=>fromBackup({...toBackup(s),settings:{customBanks:'invalid'}}));
});

test('append JSON and Markdown without importing history, replacing current round or partial writes', () => {
  const s = fixture(); switchBank(s,'丙');
  const round = ensureRound(s);
  appendQuestions(s,{data:{questions:[{bank:'甲',id:1,question:'选择月亮',choices:['月','日'],answer:'A',isError:true,errorCount:10}]}},'丙');
  const row = s.questions.at(-1);
  assert.equal(row.correctAnswer,'月'); assert.equal(row.errorCount,0); assert.equal(row.isError,false);
  assert.equal(row.bank,'丙'); assert.deepEqual(round.ids,[6]);
  const text = '### 1. 【多选】偶数\n- A. 2\n- B. 3\n- C. 4\n**答案：**C, A\n解析：第一行\n第二行\n题干：[判断题] 2 + 2 = 4\n答案：对';
  assert.equal(appendQuestions(s,text,'丙'),2);
  assert.equal(s.questions.at(-2).correctAnswer,'AC');
  assert.equal(s.questions.at(-2).explanation,'第一行\n第二行');
  assert.equal(s.questions.at(-1).correctAnswer,'正确');
  assert.ok(s.questions.slice(-3).every(canGrade));
  const before = structuredClone(s);
  assert.throws(()=>appendQuestions(s,text+'\n3. 题目不完整','丙'));
  assert.throws(()=>appendQuestions(s,text,'甲'));
  assert.deepEqual(s,before);
});

test('review updates calendar and mastery only, keeps error count and practice response', () => {
  const s = fixture(), q = s.questions[0];
  submit(s,q,[1]); const previous = structuredClone(q);
  submit(s,q,[0],'review');
  assert.deepEqual(q,{...previous,isMastered:true});
  const day = s.studyDays.find(d=>d.dateKey===localDate());
  assert.deepEqual([day.answeredCount,day.correctCount],[2,1]);
  submit(s,q,[1],'review'); assert.deepEqual(q,previous);
});

test('weighted exams exclude invalid keys, retain practice responses, and count only answered questions', () => {
  const s = fixture(), q = s.questions[0];
  submit(s,q,[1]);
  const available = pools(s), plan = examDefaults(s,available);
  assert.equal(available.single.length,1);
  plan.sections[0].pointsHundredths=800;
  plan.sections[1].pointsHundredths=101;
  plan.sections[2].pointsHundredths=99;
  assert.deepEqual(checkPlan(plan,available),{total:3,score:1000});
  const exam = startExam(s,plan);
  assert.throws(()=>switchBank(s,'乙'));
  assert.throws(()=>createBank(s,'丁'));
  exam.answers[1] = {selected:[0]}; exam.answers[2] = {selected:[0]};
  assert.equal(finishExam(s),90); // 90.1% truncates, so no celebration.
  assert.equal(finishExam(s),undefined);
  assert.equal(q.userSelectedAnswer,'三'); assert.equal(q.isLastAnswerCorrect,false);
  assert.equal(s.questions[2].isError,false);
  assert.equal(scoreLabel(s.examResults[0]),'9.01 / 10 分');
  const saved = fromBackup(toBackup(s));
  const day = saved.studyDays.find(d=>d.dateKey===localDate());
  assert.deepEqual([day.answeredCount,day.examCount],[3,1]);
  assert.equal(scoreLabel(saved.examResults[0]),'9.01 / 10 分');
  assert.equal(scoreLabel({correctAnswers:2,totalQuestions:3,detailsJson:'[]'}),'66 / 100 分');
});

test('invalid exam counts, scores and stale inventory cannot create a paper', () => {
  const s = fixture(), available = pools(s);
  const plan = examDefaults(s,available);
  for (const patch of [{count:0},{count:1.5},{count:2},{pointsHundredths:0},{pointsHundredths:1.5},{pointsHundredths:100000}]) {
    const bad = structuredClone(plan); Object.assign(bad.sections[0],patch);
    assert.throws(()=>startExam(s,bad)); assert.equal(s.ui.exam,null);
  }
  assert.throws(()=>startExam(s,{...plan,sections:[]}));
  assert.throws(()=>startExam(s,{...plan,minutes:181}));
  switchBank(s,'乙'); assert.throws(()=>startExam(s,plan));
});

test('reminder fires once per local day only in the requested minute, never mid-exam', () => {
  const s = fixture(), now = new Date(2024,1,2,20,30,1), key = localDate(now);
  assert.equal(dueReminder(s,key,now),null);
  s.settings.dailyReminder = true; s.settings.customReminderMessage = '今天加油';
  assert.equal(dueReminder(s,key,now),'今天加油');
  assert.equal(dueReminder(s,key,new Date(now.getTime()+60000)),null);
  s.ui.reminded=key;
  assert.equal(dueReminder(s,key,now),null);
  s.ui.reminded=null;
  startExam(s,1,1);
  assert.equal(dueReminder(s,key,now),null);
});
