/**
 * Bộ nhận diện Logo BlueMoon nâng cấp phong cách Architectural Crest (Khách sạn 5 sao):
 * - Khung huy hiệu Midnight Obsidian bo góc kép viền Champagne Gold
 * - Trăng khuyết ngọc trai bạc + Tháp đôi Penthouse + Quỹ đạo vàng kim + Sao 4 cánh
 * - Typography Serif (Playfair Display) tách sắc độ BLUE và MOON
 */
function BlueMoonLogo({ variant = 'dark', collapsed = false, width = 205 }) {
  const isDark = variant === 'dark';
  const idSuffix = isDark ? 'D' : 'L';

  if (collapsed) {
    return (
      <svg width="42" height="42" viewBox="0 0 58 58" fill="none" xmlns="http://www.w3.org/2000/svg" aria-label="BlueMoon">
        <defs>
          <linearGradient id={`bmCrestBgCol${idSuffix}`} x1="0" y1="0" x2="0" y2="52" gradientUnits="userSpaceOnUse">
            <stop offset="0%" stopColor="#0E294D" />
            <stop offset="100%" stopColor="#061121" />
          </linearGradient>
          <linearGradient id={`bmGoldCol${idSuffix}`} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#F7E7B4" />
            <stop offset="50%" stopColor="#D4AF37" />
            <stop offset="100%" stopColor="#996515" />
          </linearGradient>
          <linearGradient id={`bmMoonCol${idSuffix}`} x1="15%" y1="10%" x2="85%" y2="90%">
            <stop offset="0%" stopColor="#FFFFFF" />
            <stop offset="55%" stopColor="#DCE8F5" />
            <stop offset="100%" stopColor="#8FA8C8" />
          </linearGradient>
        </defs>
        <g transform="translate(3, 3)">
          <rect x="0.75" y="0.75" width="50.5" height="50.5" rx="12" fill={`url(#bmCrestBgCol${idSuffix})`} stroke={`url(#bmGoldCol${idSuffix})`} strokeWidth="1.5" />
          <rect x="3.5" y="3.5" width="45" height="45" rx="9.5" stroke="#F7E7B4" strokeOpacity="0.28" strokeWidth="0.6" />
          <path d="M8 33C6 27 15 19 27 16C39 13 46 15 45 20" stroke={`url(#bmGoldCol${idSuffix})`} strokeWidth="0.9" strokeOpacity="0.45" />
          <path d="M25.5 11.5C18.5 12.2 13 18.1 13 25.3C13 33 19.2 39.2 26.9 39.2C30.2 39.2 33.2 38.1 35.6 36.2C33.1 37.1 30.3 37.4 27.5 36.8C20.8 35.3 16.6 28.7 18.1 22C19.1 17.5 22.1 13.9 25.5 11.5Z" fill={`url(#bmMoonCol${idSuffix})`} />
          <path d="M28 43V24L33.5 22V43H28Z" fill="#0F2646" stroke="#E5C158" strokeWidth="0.85" />
          <path d="M35 43V28L39.5 29.5V43H35Z" fill="#0B1C36" stroke="#D4AF37" strokeWidth="0.8" />
          <line x1="12" y1="43" x2="43" y2="43" stroke="#D4AF37" strokeWidth="0.8" strokeOpacity="0.7" />
          <path d="M45 20C46 26 37 33 25 36C13 39 7 37 8 33" stroke="#F7E7B4" strokeWidth="1.25" />
          <path d="M38 12L38.9 14.3L41.2 15.2L38.9 16.1L38 18.4L37.1 16.1L34.8 15.2L37.1 14.3L38 12Z" fill="#F7E7B4" />
        </g>
      </svg>
    );
  }

  return (
    <svg
      width={width}
      height={Math.round((width * 60) / 260)}
      viewBox="0 0 260 60"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      style={{ display: 'block', userSelect: 'none' }}
      aria-label="BlueMoon — Smart Living, Better Management"
    >
      <defs>
        <linearGradient id={`bmCrestBg${idSuffix}`} x1="0" y1="0" x2="0" y2="52" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#0E294D" />
          <stop offset="100%" stopColor="#061121" />
        </linearGradient>
        <linearGradient id={`bmGoldGrad${idSuffix}`} x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor={isDark ? '#F7E7B4' : '#D4AF37'} />
          <stop offset="52%" stopColor={isDark ? '#D4AF37' : '#B8860B'} />
          <stop offset="100%" stopColor={isDark ? '#996515' : '#8A6212'} />
        </linearGradient>
        <linearGradient id={`bmSilverMoon${idSuffix}`} x1="15%" y1="10%" x2="85%" y2="90%">
          <stop offset="0%" stopColor="#FFFFFF" />
          <stop offset="55%" stopColor="#DCE8F5" />
          <stop offset="100%" stopColor="#8FA8C8" />
        </linearGradient>
      </defs>

      <g transform="translate(4, 4)">
        <rect x="0.75" y="0.75" width="50.5" height="50.5" rx="12" fill={`url(#bmCrestBg${idSuffix})`} stroke={`url(#bmGoldGrad${idSuffix})`} strokeWidth="1.5" />
        <rect x="3.5" y="3.5" width="45" height="45" rx="9.5" stroke="#F7E7B4" strokeOpacity="0.28" strokeWidth="0.6" />
        <path d="M8 33C6 27 15 19 27 16C39 13 46 15 45 20" stroke={`url(#bmGoldGrad${idSuffix})`} strokeWidth="0.9" strokeOpacity="0.45" />
        <path d="M25.5 11.5C18.5 12.2 13 18.1 13 25.3C13 33 19.2 39.2 26.9 39.2C30.2 39.2 33.2 38.1 35.6 36.2C33.1 37.1 30.3 37.4 27.5 36.8C20.8 35.3 16.6 28.7 18.1 22C19.1 17.5 22.1 13.9 25.5 11.5Z" fill={`url(#bmSilverMoon${idSuffix})`} />
        <path d="M28 43V24L33.5 22V43H28Z" fill="#0F2646" stroke="#E5C158" strokeWidth="0.85" />
        <path d="M35 43V28L39.5 29.5V43H35Z" fill="#0B1C36" stroke="#D4AF37" strokeWidth="0.8" />
        <line x1="12" y1="43" x2="43" y2="43" stroke="#D4AF37" strokeWidth="0.8" strokeOpacity="0.7" />
        <path d="M45 20C46 26 37 33 25 36C13 39 7 37 8 33" stroke="#F7E7B4" strokeWidth="1.25" />
        <path d="M38 12L38.9 14.3L41.2 15.2L38.9 16.1L38 18.4L37.1 16.1L34.8 15.2L37.1 14.3L38 12Z" fill="#F7E7B4" />
      </g>

      <text x="68" y="29" fontFamily="'Playfair Display', Georgia, serif" fontSize="21" fontWeight="700" letterSpacing="2.4">
        <tspan fill={isDark ? '#FFFFFF' : '#0B1E38'}>BLUE</tspan>
        <tspan fill={`url(#bmGoldGrad${idSuffix})`}>MOON</tspan>
      </text>

      <line x1="69" y1="36" x2="152" y2="36" stroke={isDark ? '#D4AF37' : '#B8860B'} strokeOpacity="0.52" strokeWidth="0.7" />
      <path d="M158 33.5L158.8 35.2L160.5 36L158.8 36.8L158 38.5L157.2 36.8L155.5 36L157.2 35.2L158 33.5Z" fill={isDark ? '#F7E7B4' : '#B8860B'} />
      <line x1="164" y1="36" x2="248" y2="36" stroke={isDark ? '#D4AF37' : '#B8860B'} strokeOpacity="0.52" strokeWidth="0.7" />

      <text x="69" y="48" fontFamily="'Be Vietnam Pro', sans-serif" fontSize="7.6" fontWeight="600" letterSpacing="1.4" fill={isDark ? '#CBD5E1' : '#5C677D'}>
        SMART LIVING • BETTER MANAGEMENT
      </text>
    </svg>
  );
}

export default BlueMoonLogo;
