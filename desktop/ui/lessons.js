const lessons = {
  guide: { title: 'HOHO 电脑版使用演示', file: 'hoho-guide.mp4', summary: '学习总览 → 练习 → 模拟考试 → 复习。视频使用示例题库，不会改变你的记录。' },
  sine: { title: '正弦波与相位', file: 'sine.mp4', summary: '观察正弦波的左右平移。频率不变时，相位差决定两个波形在时间轴上的偏移。' },
};
const dialog = document.querySelector('#lesson');
const video = dialog.querySelector('video');
const error = dialog.querySelector('#lesson-error');

export function openLesson(id) {
  const lesson = lessons[id];
  if (!lesson || dialog.open) return;
  dialog.querySelector('#lesson-title').textContent = lesson.title;
  dialog.querySelector('#lesson-summary').textContent = lesson.summary;
  error.hidden = true;
  video.src = `./media/${lesson.file}`;
  dialog.showModal();
}
video.addEventListener('error', () => { if (dialog.open) error.hidden = false; });
dialog.addEventListener('close', () => {
  video.pause();
  video.removeAttribute('src');
  video.load();
});
