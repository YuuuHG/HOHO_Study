import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { createRequire } from 'node:module';
import { fromBackup, toBackup, validateState, grade, canGrade, filtered, startRound, ensureRound, submit, startExam, finishExam } from '../core.mjs';
const require = createRequire(import.meta.url);
const { Storage } = require('../storage.cjs');
import { emptyState, appendQuestions } from '../core.mjs';
import { bankNames, createBank } from '../study.mjs';
const bank = Array.from({length: 200}, (_, i) => ({text: '测试项 ' + i, options: ['甲','乙'], correctAnswer:'甲'}));
function state() { return fromBackup({ questions: bank }); }

test('blank installations persist without sample content but cannot overwrite data via restore', () => {
  const s = validateState(JSON.parse(JSON.stringify(emptyState())));
  assert.deepEqual(s.questions, []);
  assert.deepEqual(s.settings.customBanks, []);
  assert.deepEqual(bankNames(s), ['我的题库']);
  assert.throws(() => fromBackup(s));
  assert.throws(() => fromBackup({questions: []}));
  assert.throws(() => toBackup(s));
  assert.throws(() => validateState({...s,ui:{}}));
  assert.equal(ensureRound(s).ids.length,0);
  createBank(s,'新库');
  assert.deepEqual(bankNames(s), ['新库']);
  assert.equal(appendQuestions(s,JSON.stringify(bank.slice(0,1)),s.ui.bank),1);
  assert.equal(s.questions[0].bank, '新库');
  const blank = emptyState();
  createBank(blank,'我的题库');
  assert.deepEqual(blank.settings.customBanks,['我的题库']);
});
test('all synthetic questions normalize without losing content', () => {
  const s = state(); assert.equal(s.questions.length, bank.length);
  s.questions.forEach((q, i) => { assert.equal(q.text, bank[i].text); assert.deepEqual(q.options, bank[i].options); assert.equal(q.correctAnswer, bank[i].correctAnswer); });
});
test('single, multiple and judgment grade correctly; invalid answer rejected', () => {
  const s = state();
  assert.equal(grade({ ...s.questions[0], options: ['甲', '乙'], correctAnswer: '乙' }, [1]), true);
  assert.equal(grade({ type: 'multiple', options: ['甲', '乙', '丙'], correctAnswer: 'AC' }, [2, 0]), true);
  assert.equal(grade({ type: 'true_false', options: ['正确', '错误'], correctAnswer: '正确' }, [1]), false);
  assert.equal(canGrade({ ...s.questions[0], correctAnswer: '不存在' }), false);
});
test('wrong practice answer adds error history; correct retry never deletes it', () => {
  const s = state(), q = s.questions[0];
  const wrong = q.options.findIndex(x => x !== q.correctAnswer);
  submit(s, q, [wrong]); const after = structuredClone(q);
  assert.equal(q.isError, true); assert.equal(q.errorCount, 1);
  submit(s, q, [q.options.indexOf(q.correctAnswer)], 'review');
  assert.deepEqual(q, { ...after, isMastered: true });
});
test('portable backup round-trip retains all Android record fields', () => {
  const s = state(), q = s.questions[10];
  Object.assign(q, { isError: true, isMastered: true, isFavorite: true, errorCount: 8, answeredCount: 12, correctCount: 4, userSelectedAnswer: q.options[0], isLastAnswerCorrect: false, timestamp: 1234 });
  const restored = fromBackup(toBackup(s)); assert.deepEqual(restored.questions, s.questions);
});
test('random round and answers persist after JSON recreation; explicit reset masks previous answers', () => {
  const s = state(); s.ui.order = 'random';
  const q = s.questions[0]; q.userSelectedAnswer = q.options[0]; q.isLastAnswerCorrect = false;
  const r = ensureRound(s); assert.ok(r.answers[q.id]);
  const oldOrder = [...r.ids]; r.index = 193;
  const reloaded = fromBackup(JSON.parse(JSON.stringify(s)));
  assert.deepEqual(ensureRound(reloaded).ids, oldOrder); assert.equal(ensureRound(reloaded).index, 193);
  const previousQuestions = structuredClone(reloaded.questions);
  startRound(reloaded);
  assert.deepEqual(ensureRound(fromBackup(JSON.parse(JSON.stringify(reloaded)))).answers, {});
  assert.deepEqual(reloaded.questions, previousQuestions);
});
test('error review is in original order and mastered history remains accessible', () => {
  const s = state(); for (const i of [9, 2, 5]) s.questions[i].isError = true;
  s.questions[5].isMastered = true;
  assert.deepEqual(filtered(s, { errors: true }).map(x => x.id), [3, 6, 10]);
  assert.deepEqual(filtered(s, { errors: true, unmastered: true }).map(x => x.id), [3, 10]);
});
test('malformed and duplicate backups reject without overwriting state', () => {
  assert.throws(() => fromBackup({ schemaVersion: 99, questions: bank }));
  const s = state(); s.questions[1].id = s.questions[0].id; assert.throws(() => validateState(s));
  assert.throws(() => fromBackup({ questions: [{ text: '<script>bad</script>' }] }));
});
test('atomic store relocates with all records and preserves previous version', () => {
  const temporary = fs.mkdtempSync(path.join(os.tmpdir(), 'hoho-desktop-test-'));
  const storage = new Storage(path.join(temporary, 'original', 'data'));
  const s = state(); storage.write(s); s.questions[0].isFavorite = true; storage.write(s);
  assert.equal(JSON.parse(fs.readFileSync(storage.backup, 'utf8')).questions[0].isFavorite, false);
  fs.renameSync(path.join(temporary, 'original'), path.join(temporary, 'moved'));
  assert.deepEqual(new Storage(path.join(temporary, 'moved', 'data')).read(), s);
});
test('exam snapshots and summary save exactly once', () => {
  const s = state(); const e = startExam(s, 25, 30); assert.equal(e.ids.length, 25);
  finishExam(s); assert.equal(s.examResults.length, 1); assert.equal(s.examResults[0].totalQuestions, 25);
  assert.equal(JSON.parse(s.examResults[0].detailsJson).length, 25);
  finishExam(s); assert.equal(s.examResults.length, 1);
});
