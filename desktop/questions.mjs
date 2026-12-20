// Read question files, not backups. Leave unknown answers ungradable rather than guessing.
function typeOf(value) {
  const type = String(value || '').trim().toLowerCase();
  if (type.includes('单选')) return 'single';
  if (type.includes('多选')) return 'multiple';
  if (type.includes('判断')) return 'true_false';
  return type;
}

function parseText(source) {
  const questions = [];
  let q;
  for (const raw of source.split(/\r?\n/)) {
    const line = raw.trim().replace(/^\*+\s*|\s*\*+$/g,'').trim();
    if (!line) continue;
    const header = /^(?:#+\s*\d+\s*[.、:：)]?|\d+[.、\s):：]|题[目干][:：])\s*(.*)/.exec(line);
    if (header) {
      const tag = /[\[【（(](单选|多选|判断)题?[\]】）)]/.exec(header[1]);
      q = {text:header[1].replace(tag?.[0] || '', '').trim(), type:typeOf(tag?.[1]), options:[]};
      questions.push(q);
      continue;
    }
    if (!q) continue;
    const option = /^(?:-\s*)?(?:[A-Z][.、\s:：]|\[[A-Z]\])\s*(.+)$/i.exec(line);
    const field = /^(\S+?)\s*[:：]\s*\**\s*(.*)$/i.exec(line);
    if (option && q.answer == null) { q.options.push(option[1].trim()); continue; }
    if (field) {
      const [,label,value] = field;
      if (/^(正确答案|答案|answer)$/i.test(label)) { q.answer = value; continue; }
      if (/^(解析|详解|explanation|analysis)$/i.test(label)) { q.explanation = value; continue; }
      if (/^(分类|category)$/i.test(label)) { q.category = value; continue; }
      if (/^(题型|type)$/i.test(label)) { q.type = typeOf(value); continue; }
      if (/^(题库|bank)$/i.test(label)) continue;
    }
    if (q.explanation != null) q.explanation += '\n' + line;
    else if (!q.options.length && q.answer == null) q.text += '\n' + line;
  }
  return questions;
}

const truth = /^(对|正确|T|true|1)$/i;
const falsehood = /^(错|错误|F|false|0)$/i;
const separators = /[,，;；/|、]/;
function normalize(q, index) {
  const text = String(q.text ?? q.question ?? q.title ?? q.content ?? '').trim();
  const raw = q.options ?? q.optionsRaw ?? q.choices ?? q.answers ?? [];
  let options = (Array.isArray(raw) ? raw : String(raw).split('///')).map(x => String(x).trim());
  let correctAnswer = String(q.correctAnswer ?? q.correct_answer ?? q.answer ?? q.correct ?? '').trim();
  const letters = correctAnswer.replace(/[\s,，;；/|、]/g,'').toUpperCase();
  const abbreviations = /^[A-Z]+$/.test(letters) && [...letters].every(c => c.charCodeAt(0)-65 < options.length);
  let type = typeOf(q.type);
  if (!type) {
    if ((!options.length && (truth.test(correctAnswer) || falsehood.test(correctAnswer))) ||
        (options.length === 2 && options.some(x => /^(对|错|正确|错误|True|False)$/i.test(x)))) type = 'true_false';
    else if (!options.includes(correctAnswer) && (separators.test(correctAnswer) || (abbreviations && letters.length > 1))) type = 'multiple';
    else type = 'single';
  }
  if (type === 'true_false' && !options.length) options = ['正确','错误'];
  if (!text || options.length < 2 || options.some(x => !x) || !correctAnswer)
    throw Error('第 ' + (index+1) + ' 道题缺少题干、选项或答案，未追加任何题目');
  if (type === 'multiple') {
    if (abbreviations) correctAnswer = [...letters].sort().join('');
    else {
      const parts = correctAnswer.split(separators).map(x=>x.trim()).filter(Boolean);
      const indices = parts.map(part => options.findIndex(x => x.toLowerCase() === part.toLowerCase()));
      if (indices.length && indices.every(i => i >= 0))
        correctAnswer = indices.map(i => String.fromCharCode(65+i)).sort().join('');
    }
  } else if (!options.includes(correctAnswer)) {
    if (/^[A-Z]$/i.test(correctAnswer)) correctAnswer = options[letters.charCodeAt(0)-65] ?? correctAnswer;
    if (type === 'true_false' && !options.includes(correctAnswer)) {
      const pattern = truth.test(correctAnswer) ? truth : falsehood.test(correctAnswer) ? falsehood : null;
      if (pattern) correctAnswer = options.find(x => pattern.test(x)) || correctAnswer;
    }
  }
  return {text, options, type, correctAnswer, needsReview:Boolean(q.needsReview),
    category:String(q.category || q.tag || '导入').trim() || '导入',
    explanation:String(q.explanation ?? q.analysis ?? q.desc ?? q.description ?? '').trim(),
    tagsRaw:String(q.tagsRaw ?? q.tags ?? '')};
}

export function questionRows(input) {
  let raw = input;
  if (typeof input === 'string') {
    const source = input.trim();
    raw = source.startsWith('{') || source.startsWith('[') ? JSON.parse(source) : parseText(source);
  }
  const rows = Array.isArray(raw) ? raw : raw?.questions ?? raw?.list ?? raw?.data?.questions ?? raw?.data;
  if (!Array.isArray(rows) || !rows.length) throw Error('没有可导入的题目');
  return rows.map(normalize);
}
