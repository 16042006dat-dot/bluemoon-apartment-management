import { useEffect, useState } from 'react';

const BANNER_PHASES = [
  {
    key: 'morning',
    sky: 'linear-gradient(120deg, #0D3B66 0%, #1B5E91 44%, #3B8CC9 78%, #77BCE8 100%)',
    sunOpacity: 0.92,
    sunColor: 'radial-gradient(circle, rgba(255, 249, 214, 0.95) 0%, rgba(253, 224, 130, 0.42) 45%, transparent 72%)',
    sunTop: '8%',
    cloudFill: '#FFFFFF',
    cloudOpacity: 0.58,
    starOpacity: 0,
    windowOpacity: 0.22,
    buildingTint: '#14385F',
    buildingFront: '#1A4675',
  },
  {
    key: 'afternoon',
    sky: 'linear-gradient(120deg, #1E1B4B 0%, #5B2A5E 40%, #B4533C 74%, #E89954 100%)',
    sunOpacity: 0.88,
    sunColor: 'radial-gradient(circle, rgba(255, 237, 179, 0.92) 0%, rgba(249, 115, 22, 0.45) 48%, transparent 74%)',
    sunTop: '28%',
    cloudFill: '#FDE2C4',
    cloudOpacity: 0.48,
    starOpacity: 0.35,
    windowOpacity: 0.62,
    buildingTint: '#231D42',
    buildingFront: '#2E234D',
  },
  {
    key: 'night',
    sky: 'linear-gradient(120deg, #050F1F 0%, #0A1E3A 50%, #112D54 85%, #183E70 100%)',
    sunOpacity: 0,
    sunColor: 'radial-gradient(circle, rgba(243, 229, 171, 0.25) 0%, transparent 70%)',
    sunTop: '14%',
    cloudFill: '#CBD5E1',
    cloudOpacity: 0.2,
    starOpacity: 1,
    windowOpacity: 0.92,
    buildingTint: '#0B1E38',
    buildingFront: '#102A4C',
  },
];

const BANNER_STARS = [
  [54, 14, 2], [62, 24, 1.5], [70, 11, 2.2], [79, 19, 1.7], [88, 12, 2], [94, 26, 1.5],
  [46, 22, 1.4], [66, 36, 1.6], [83, 33, 1.8],
];

const BANNER_CLOUDS = [
  { top: '12%', width: 120, duration: '34s', delay: '-4s' },
  { top: '34%', width: 92, duration: '44s', delay: '-20s' },
  { top: '20%', width: 78, duration: '29s', delay: '-14s' },
];

const BANNER_WINDOWS = [
  [36, 74], [58, 74], [36, 98], [58, 122], [36, 144],
  [112, 46], [136, 46], [160, 46], [112, 72], [136, 72], [160, 96], [112, 120], [136, 142],
  [200, 90], [220, 90], [200, 116], [220, 138],
  [264, 68], [286, 68], [264, 94], [286, 118], [264, 142],
];

/**
 * Nền động Sáng -> Chiều -> Tối tự động cho các khung Banner (Admin Dashboard & Cổng Cư dân):
 * - Chuyển màu bầu trời mượt mà không cần ấn tay
 * - Mây trôi ngang, máy bay bay lướt kèm vệt khói & đèn nhấp nháy
 * - Cụm tòa chung cư BlueMoon bật/tắt đèn cửa sổ theo thời gian trong ngày
 */
function DynamicSkyBannerBackdrop() {
  const [phaseIdx, setPhaseIdx] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setPhaseIdx((prev) => (prev + 1) % BANNER_PHASES.length);
    }, 9000);
    return () => clearInterval(timer);
  }, []);

  const phase = BANNER_PHASES[phaseIdx];

  return (
    <div
      aria-hidden="true"
      style={{
        position: 'absolute',
        inset: 0,
        overflow: 'hidden',
        pointerEvents: 'none',
        zIndex: 0,
      }}
    >
      {/* Cross-fading Day -> Sunset -> Night sky */}
      {BANNER_PHASES.map((p, idx) => (
        <div
          key={p.key}
          style={{
            position: 'absolute',
            inset: 0,
            background: p.sky,
            opacity: idx === phaseIdx ? 1 : 0,
            transition: 'opacity 2.6s ease-in-out',
          }}
        />
      ))}

      {/* Subtle left readability vignette so text stays crisp in morning/afternoon/night */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          background: 'linear-gradient(90deg, rgba(6, 17, 33, 0.52) 0%, rgba(6, 17, 33, 0.22) 52%, transparent 100%)',
        }}
      />

      {/* Morning / Sunset Sun Glow */}
      <div
        style={{
          position: 'absolute',
          right: '24%',
          top: phase.sunTop,
          width: 170,
          height: 170,
          borderRadius: '50%',
          background: phase.sunColor,
          opacity: phase.sunOpacity,
          transition: 'opacity 2.6s ease-in-out, top 2.6s ease-in-out, background 2.6s ease-in-out',
        }}
      />

      {/* Twinkling stars (fade in at sunset & night) */}
      <div style={{ position: 'absolute', inset: 0, opacity: phase.starOpacity, transition: 'opacity 2.4s ease-in-out' }}>
        {BANNER_STARS.map(([left, top, size], i) => (
          <span
            key={i}
            className="bm-star"
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: size,
              height: size,
              animationDelay: `${(i % 5) * 0.55}s`,
            }}
          />
        ))}
      </div>

      {/* Drifting fluffy SVG clouds */}
      {BANNER_CLOUDS.map((cloud, i) => (
        <svg
          key={i}
          className="bm-sky-cloud"
          viewBox="0 0 120 44"
          style={{
            top: cloud.top,
            left: 0,
            width: cloud.width,
            height: 'auto',
            opacity: phase.cloudOpacity,
            animationDuration: cloud.duration,
            animationDelay: cloud.delay,
            transition: 'opacity 2.4s ease-in-out',
          }}
        >
          <path
            d="M24 38H96C106 38 114 31 114 23C114 15.5 107.5 10 99.5 10C97.2 10 95 10.6 93 11.6C89.5 4.8 81.8 0 73 0C62.4 0 53.5 6.8 50.8 16C48.8 15 46.5 14.4 44 14.4C35.8 14.4 29.2 20.6 29 28.4C27.4 27.9 25.7 27.6 24 27.6C17.4 27.6 12 32.2 12 37.8C12 38 24 38 24 38Z"
            fill={phase.cloudFill}
            style={{ transition: 'fill 2.4s ease-in-out' }}
          />
        </svg>
      ))}

      {/* Gliding Airplane with contrail & blinking beacon */}
      <svg
        className="bm-plane-right"
        viewBox="0 0 120 26"
        style={{
          top: '22%',
          left: 0,
          width: 112,
          height: 24,
          animationDuration: '24s',
          animationDelay: '-6s',
        }}
      >
        <defs>
          <linearGradient id="bmBannerContrail" x1="0%" y1="50%" x2="100%" y2="50%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.55" />
          </linearGradient>
        </defs>
        <line x1="0" y1="13" x2="88" y2="13" stroke="url(#bmBannerContrail)" strokeWidth="1.6" strokeLinecap="round" />
        <path
          d="M88 12.2L97 12.2L101 6.5L103.5 6.5L101.2 12.2L109 12.2L112 9.5L113.8 9.5L112.4 13L113.8 16.5L112 16.5L109 13.8L101.2 13.8L103.5 19.5L101 19.5L97 13.8L88 13.8Z"
          fill="#F8FAFC"
          fillOpacity="0.92"
        />
        <circle className="bm-plane-beacon" cx="101.5" cy="13" r="1.7" fill="#EF4444" />
      </svg>

      {/* Luxury BlueMoon Apartment Skyline (right side) */}
      <svg
        viewBox="0 0 340 190"
        style={{
          position: 'absolute',
          right: 12,
          bottom: 0,
          width: 310,
          height: 180,
          opacity: 0.72,
          pointerEvents: 'none',
        }}
      >
        <rect
          x="22"
          y="56"
          width="62"
          height="134"
          rx="2.5"
          fill={phase.buildingTint}
          stroke="#D4AF37"
          strokeOpacity="0.45"
          strokeWidth="1"
          style={{ transition: 'fill 2.4s ease-in-out' }}
        />
        <rect
          x="98"
          y="24"
          width="82"
          height="166"
          rx="2.5"
          fill={phase.buildingFront}
          stroke="#E5C158"
          strokeOpacity="0.6"
          strokeWidth="1.2"
          style={{ transition: 'fill 2.4s ease-in-out' }}
        />
        <rect
          x="190"
          y="70"
          width="52"
          height="120"
          rx="2.5"
          fill={phase.buildingTint}
          stroke="#D4AF37"
          strokeOpacity="0.42"
          strokeWidth="0.9"
          style={{ transition: 'fill 2.4s ease-in-out' }}
        />
        <rect
          x="252"
          y="46"
          width="62"
          height="144"
          rx="2.5"
          fill={phase.buildingFront}
          stroke="#D4AF37"
          strokeOpacity="0.5"
          strokeWidth="1"
          style={{ transition: 'fill 2.4s ease-in-out' }}
        />
        {/* Golden penthouse crown lines */}
        <line x1="98" y1="24" x2="180" y2="24" stroke="#F3E5AB" strokeWidth="1.8" strokeOpacity="0.85" />
        <line x1="252" y1="46" x2="314" y2="46" stroke="#E5C158" strokeWidth="1.4" strokeOpacity="0.7" />
        {/* Apartment windows glowing warmly at sunset & night */}
        {BANNER_WINDOWS.map(([x, y], i) => (
          <rect
            key={i}
            className={i % 3 === 0 ? 'bm-window-live' : undefined}
            x={x}
            y={y}
            width="12"
            height="5"
            rx="1"
            fill={i % 2 === 0 ? '#F3E5AB' : '#FDE68A'}
            fillOpacity={phase.windowOpacity}
            style={{
              transition: 'fill-opacity 2.4s ease-in-out',
              ...(i % 3 === 0 ? { animationDuration: `${4.5 + (i % 4)}s` } : {}),
            }}
          />
        ))}
      </svg>
    </div>
  );
}

export default DynamicSkyBannerBackdrop;
