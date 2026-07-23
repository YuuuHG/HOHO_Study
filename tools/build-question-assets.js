const fs = require("fs");
const path = require("path");

const projectRoot = path.resolve(__dirname, "..");
const sourceRoot = path.resolve(projectRoot, "..", "..", "tiku-review");
const sources = [
  ["single.json", "single"],
  ["multiple.json", "multiple"],
  ["true_false.json", "true_false"],
];

function valueFromLine(line, key) {
  const marker = `"${key}":`;
  const markerIndex = line.indexOf(marker);
  if (markerIndex < 0) return "";
  let value = line.slice(markerIndex + marker.length).trim();
  if (value.endsWith(",")) value = value.slice(0, -1).trim();
  if (value.startsWith('"')) value = value.slice(1);
  if (value.endsWith('"')) value = value.slice(0, -1);
  return value.replace(/\\"/g, '"').replace(/\\\\/g, "\\").trim();
}

function normalizeCategory(rawCategory, text) {
  const raw = (rawCategory || "").trim();
  const sample = `${raw} ${text}`.toLowerCase();
  const rules = [
    [/安全|规范|防护|急停|危险|职业道德|文明生产|触电|消防|劳保|环境保护|工匠精神|质量管理/, "安全规范"],
    [/fanuc|发那科/, "FANUC 系统"],
    [/\babb\b|abb机器人/, "ABB 系统"],
    [/kuka|库卡/, "KUKA 系统"],
    [/yaskawa|安川/, "安川系统"],
    [/坐标|tcp|工具中心点|位姿|姿态|运动学|动力学|轨迹|外部轴|轴分类/, "坐标与运动"],
    [/焊|弧焊|点焊|摆焊/, "焊接应用"],
    [/视觉|相机|图像|标定/, "机器视觉"],
    [/plc|电气|电路|变频|继电器|变压器|电工工具|电磁波/, "PLC 与电气控制"],
    [/i\/o|io信号|输入输出|通信|总线|profinet|devicenet/, "I/O 与通信"],
    [/编程|指令|程序|rapid|krl/, "编程与指令"],
    [/维护|保养|故障|报警|诊断|润滑|设备档案|设备管理/, "维护与故障"],
    [/仿真|roboguide|robotstudio|workvisual/, "仿真"],
    [/传感|编码器|检测|测量|仪器|光栅|电阻|接地|位移|语音|声学/, "传感与测量"],
    [/搬运|码垛|喷涂|装配|打磨|应用场景/, "应用场景"],
    [/驱动|伺服|电机|减速器|机械|液压|气动|流体|公差|制图|齿轮|轴承|材料|制造|机床/, "机械与驱动"],
    [/调试|自动化|控制系统|工控|人机|显示|步进|调速|仓储|辅助设备/, "自动化基础"],
    [/机器人基础|基础知识|概述|机器人技术|工业机器人|机器人结构|机器人组成|机器人性能|机器人负载|机器人系统|机器人控制|机器人精度|机器人操作|机器人校准|机器人应用|机器人运动|机器人辅助|机器人工具/, "机器人基础"],
  ];
  for (const [pattern, category] of rules) {
    if (pattern.test(sample)) return category;
  }
  return raw || "机器人基础";
}

function parseLooseFile(fileName, fallbackType) {
  const input = fs.readFileSync(path.join(sourceRoot, fileName), "utf8");
  const lines = input.split(/\r?\n/);
  const questions = [];
  let current = null;
  let inOptions = false;

  function flush() {
    if (!current || !current.text) return;
    const type = current.type || fallbackType;
    const options =
      current.options.length > 0
        ? current.options
        : type === "true_false"
          ? ["正确", "错误"]
          : [];
    const normalized = {
      type,
      text: current.text,
      options,
      correctAnswer: current.correctAnswer,
      explanation: current.explanation,
      category: normalizeCategory(current.category, current.text),
      tags: current.tags,
      bank: "机器人题库",
    };
    const answer = normalized.correctAnswer.trim();
    const singleAnswerIsValid =
      normalized.options.includes(answer) ||
      (/^[A-F]$/i.test(answer) &&
        answer.toUpperCase().charCodeAt(0) - 65 < normalized.options.length);
    const multipleAnswerIsValid =
      /^[A-F]+$/i.test(answer) &&
      [...answer.toUpperCase()].every(
        (letter) => letter.charCodeAt(0) - 65 < normalized.options.length,
      );
    normalized.needsReview =
      answer.length === 0 ||
      normalized.options.length < 2 ||
      new Set(normalized.options).size !== normalized.options.length ||
      (type === "multiple" ? !multipleAnswerIsValid : !singleAnswerIsValid);
    questions.push(normalized);
  }

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (line === "{") {
      flush();
      current = {
        type: fallbackType,
        text: "",
        options: [],
        correctAnswer: "",
        explanation: "",
        category: "",
        tags: "",
      };
      inOptions = false;
      continue;
    }
    if (!current) continue;
    if (line.startsWith('"options": [')) {
      inOptions = true;
      continue;
    }
    if (inOptions) {
      if (line.startsWith("]")) {
        inOptions = false;
      } else if (line.startsWith('"')) {
        let option = line;
        if (option.endsWith(",")) option = option.slice(0, -1).trim();
        if (option.startsWith('"')) option = option.slice(1);
        if (option.endsWith('"')) option = option.slice(0, -1);
        current.options.push(
          option.replace(/\\"/g, '"').replace(/\\\\/g, "\\").trim(),
        );
      }
      continue;
    }
    for (const key of [
      "type",
      "text",
      "correctAnswer",
      "explanation",
      "category",
      "tags",
    ]) {
      if (line.includes(`"${key}":`)) {
        current[key] = valueFromLine(line, key);
        break;
      }
    }
  }
  flush();
  return questions;
}

const questions = sources.flatMap(([file, type]) => parseLooseFile(file, type));

const destinationDir = path.join(projectRoot, "app", "src", "main", "assets");
fs.mkdirSync(destinationDir, { recursive: true });
const destination = path.join(destinationDir, "robot_questions.json");
fs.writeFileSync(destination, JSON.stringify(questions, null, 2), "utf8");

const counts = questions.reduce(
  (result, question) => {
    result[question.type] = (result[question.type] || 0) + 1;
    result.categories[question.category] =
      (result.categories[question.category] || 0) + 1;
    return result;
  },
  { categories: {} },
);

console.log(
  JSON.stringify(
    {
      total: questions.length,
      single: counts.single || 0,
      multiple: counts.multiple || 0,
      trueFalse: counts.true_false || 0,
      categories: Object.entries(counts.categories).sort((a, b) => b[1] - a[1]),
      needsReview: questions.filter((question) => question.needsReview).length,
      destination,
    },
    null,
    2,
  ),
);
