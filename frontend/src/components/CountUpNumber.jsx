import { useEffect, useState } from 'react';

/**
 * Hiệu ứng đếm số mượt mà khi tải Dashboard KPI.
 */
function CountUpNumber({ value = 0, duration = 650, formatter }) {
  const target = Number(value) || 0;
  const [display, setDisplay] = useState(0);

  useEffect(() => {
    let frameId;
    const startTime = performance.now();

    const step = (now) => {
      const progress = Math.min((now - startTime) / duration, 1);
      const eased = 1 - Math.pow(1 - progress, 3);
      setDisplay(Math.round(target * eased));
      if (progress < 1) {
        frameId = requestAnimationFrame(step);
      }
    };

    frameId = requestAnimationFrame(step);
    return () => cancelAnimationFrame(frameId);
  }, [target, duration]);

  return formatter ? formatter(display) : display.toLocaleString('vi-VN');
}

export default CountUpNumber;
