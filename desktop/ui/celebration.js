import tokens from '../../motion-design-system/tokens.json';

// A single transparent stage outside #app survives page replacement. No queued replays.
let stop = null;
export function stopCelebration() { stop?.(); }

export function startCelebration(exam) {
  if (stop || document.hidden) return;
  const stage = document.createElement('canvas');
  stage.className = 'hoho-confetti';
  stage.setAttribute('aria-hidden', 'true');
  const ctx = stage.getContext('2d');
  if (!ctx) return;
  const spray = exam ? tokens.examSprayMs : tokens.homeSprayMs;
  const flight = exam ? tokens.examFlightMs : tokens.homeFlightMs;
  const colors = ['#FB5967', '#F79719', '#F2BE10', '#0BB685', '#3083E8', '#B15ADE'];
  const flakes = Array.from({ length: 88 }, (_, i) => ({
    side: i % 2, delay: Math.random() * spray, color: colors[i % colors.length],
    reach: .24 + Math.random() * .75, peak: .6 + Math.random() * .38,
    spin: Math.random() * 14 + 8, size: 5 + Math.random() * 5,
  }));
  function resize() {
    const ratio = Math.min(1.5, devicePixelRatio || 1);
    stage.width = innerWidth * ratio;
    stage.height = innerHeight * ratio;
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
  }
  resize();
  window.addEventListener('resize', resize);
  document.body.append(stage);
  const started = performance.now();
  let frame;
  stop = () => {
    cancelAnimationFrame(frame);
    window.removeEventListener('resize', resize);
    stage.remove();
    stop = null;
  };
  function draw(now) {
    const elapsed = now - started;
    if (elapsed >= flight + spray) return stop();
    ctx.clearRect(0, 0, innerWidth, innerHeight);
    for (const flake of flakes) {
      const t = (elapsed - flake.delay) / flight;
      if (t < 0 || t > 1) continue;
      const x = flake.reach * (1 - (1 - t) ** 4);
      const y = t < .26 ? .86 - flake.peak * (1 - (1 - t / .26) ** 2)
        : .86 - flake.peak + (.2 + flake.peak) * ((t - .26) / .74) ** 1.35;
      ctx.save();
      ctx.translate(innerWidth * (flake.side ? 1 - x : x) + 14 * Math.sin(t * flake.spin), innerHeight * y);
      ctx.rotate(t * flake.spin);
      ctx.fillStyle = flake.color;
      ctx.fillRect(-flake.size / 2, -2, flake.size, 5 * Math.cos(t * flake.spin));
      ctx.restore();
    }
    frame = requestAnimationFrame(draw);
  }
  frame = requestAnimationFrame(draw);
}
