import { useEffect, useState } from 'react';

/**
 * Cụm Mặt Trăng 3D & Quỹ Đạo Vàng Kim chuẩn 5-Star Luxury Hospitality (Chương 05).
 * Hỗ trợ hiệu ứng parallax nhẹ khi di chuyển chuột và tối ưu GPU 60fps.
 */
function MoonOrbit3D({ size = 220, interactive = true }) {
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

  const height = Math.round((size * 200) / 240);

  return (
    <div
      className="bm-moon-stage"
      style={{
        transform: interactive ? `translate3d(${offset.x}px, ${offset.y}px, 0)` : undefined,
      }}
      aria-hidden="true"
    >
      <svg width={size} height={height} viewBox="0 0 240 200" fill="none" xmlns="http://www.w3.org/2000/svg">
        <defs>
          <radialGradient id="bmMoonHalo" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#93C5FD" stopOpacity="0.4" />
            <stop offset="55%" stopColor="#D4AF37" stopOpacity="0.16" />
            <stop offset="100%" stopColor="#061121" stopOpacity="0" />
          </radialGradient>
          <radialGradient id="bmMoonSphere" cx="35%" cy="30%" r="70%">
            <stop offset="0%" stopColor="#F8FAFC" />
            <stop offset="45%" stopColor="#CBD5E1" />
            <stop offset="85%" stopColor="#64748B" />
            <stop offset="100%" stopColor="#1E293B" />
          </radialGradient>
          <linearGradient id="bmOrbitGoldRing" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#F7E7B4" stopOpacity="0.95" />
            <stop offset="50%" stopColor="#D4AF37" stopOpacity="0.48" />
            <stop offset="100%" stopColor="#F7E7B4" stopOpacity="0.95" />
          </linearGradient>
        </defs>

        {/* Hào quang tỏa sáng */}
        <circle cx="120" cy="100" r="92" fill="url(#bmMoonHalo)" />

        {/* Quỹ đạo sau mặt trăng */}
        <path
          d="M26 126C20 105 58 76 110 62C162 48 208 54 214 75"
          stroke="url(#bmOrbitGoldRing)"
          strokeWidth="1.2"
          strokeOpacity="0.45"
        />

        {/* Quả cầu Mặt trăng 3D */}
        <circle cx="120" cy="100" r="46" fill="url(#bmMoonSphere)" />
        <circle cx="104" cy="86" r="9" fill="#94A3B8" opacity="0.25" />
        <circle cx="133" cy="112" r="12" fill="#64748B" opacity="0.22" />
        <circle cx="131" cy="82" r="5" fill="#94A3B8" opacity="0.2" />
        <circle cx="102" cy="115" r="6" fill="#475569" opacity="0.2" />

        {/* Quỹ đạo trước mặt trăng */}
        <path
          d="M214 75C220 96 182 125 130 139C78 153 32 147 26 126"
          stroke="url(#bmOrbitGoldRing)"
          strokeWidth="1.8"
        />
        <ellipse
          cx="120"
          cy="100"
          rx="82"
          ry="26"
          transform="rotate(22 120 100)"
          stroke="#F3E5AB"
          strokeWidth="0.8"
          strokeOpacity="0.35"
          strokeDasharray="3 4"
        />

        {/* Các hạt sao vàng kim lấp lánh */}
        <circle className="bm-star-pulse" cx="48" cy="141" r="3" fill="#F7E7B4" />
        <circle className="bm-star-pulse" cx="195" cy="63" r="2.5" fill="#D4AF37" />
        <path
          className="bm-star-pulse"
          d="M182 40L183.5 44.5L188 46L183.5 47.5L182 52L180.5 47.5L176 46L180.5 44.5L182 40Z"
          fill="#F7E7B4"
        />
        <path
          className="bm-star-pulse"
          d="M56 54L57 57L60 58L57 59L56 62L55 59L52 58L55 57L56 54Z"
          fill="#D4AF37"
        />
      </svg>
    </div>
  );
}

export default MoonOrbit3D;
