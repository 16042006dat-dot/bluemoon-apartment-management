import { useEffect, useState } from 'react';

const STARS = [
  { top: '-12%', left: '8%', size: 3, delay: '0s' },
  { top: '6%', right: '-14%', size: 2.5, delay: '0.8s' },
  { bottom: '10%', left: '-16%', size: 2, delay: '1.6s' },
  { bottom: '-10%', right: '14%', size: 3.5, delay: '2.2s' },
  { top: '24%', left: '-10%', size: 2, delay: '1.1s' },
  { top: '-6%', right: '20%', size: 2, delay: '2.7s' },
];

/**
 * Hiệu ứng Mặt trăng 3D đặc trưng của BlueMoon:
 * - Bề mặt bạc xanh có texture xoay chậm
 * - Vòng quỹ đạo elip kèm hạt sáng di chuyển
 * - Ngôi sao nhấp nháy nhẹ + hiệu ứng parallax khi di chuyển chuột
 */
function MoonOrbit3D({ size = 180, interactive = true }) {
  const [offset, setOffset] = useState({ x: 0, y: 0 });

  useEffect(() => {
    if (!interactive) return undefined;
    const handleMove = (e) => {
      const x = ((e.clientX / window.innerWidth) - 0.5) * 14;
      const y = ((e.clientY / window.innerHeight) - 0.5) * 14;
      setOffset({ x, y });
    };
    window.addEventListener('mousemove', handleMove, { passive: true });
    return () => window.removeEventListener('mousemove', handleMove);
  }, [interactive]);

  return (
    <div
      className="bm-moon-scene"
      style={{
        width: size,
        height: size,
        transform: interactive ? `translate3d(${offset.x}px, ${offset.y}px, 0)` : undefined,
      }}
      aria-hidden="true"
    >
      {STARS.map((star, idx) => (
        <span
          key={idx}
          className="bm-star"
          style={{
            top: star.top,
            left: star.left,
            right: star.right,
            bottom: star.bottom,
            width: star.size,
            height: star.size,
            animationDelay: star.delay,
          }}
        />
      ))}

      <div className="bm-moon-orbit-wrap">
        <div className="bm-moon-orbit-runner">
          <span className="bm-moon-particle" />
        </div>
      </div>

      <div className="bm-moon-sphere" style={{ width: size, height: size }}>
        <div className="bm-moon-texture" />
      </div>
    </div>
  );
}

export default MoonOrbit3D;
