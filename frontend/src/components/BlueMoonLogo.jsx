import { Flex, Typography } from 'antd';

/**
 * Logo thương hiệu BlueMoon: Trăng khuyết bạc kết hợp quỹ đạo elip.
 * @param {'dark' | 'light'} variant - 'dark' dùng trên nền navy (chữ trắng), 'light' dùng trên nền sáng (chữ navy).
 */
function BlueMoonLogo({ variant = 'dark', collapsed = false, showSlogan = false, size = 34 }) {
  const isDark = variant === 'dark';
  const titleColor = isDark ? '#FFFFFF' : '#061A2F';
  const accentColor = isDark ? '#57D6FF' : '#1677FF';
  const sloganColor = isDark ? 'rgba(220, 232, 245, 0.72)' : '#8190A5';

  return (
    <Flex align="center" gap={10} style={{ userSelect: 'none' }}>
      <svg
        width={size}
        height={size}
        viewBox="0 0 64 64"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        style={{ flexShrink: 0 }}
        aria-hidden="true"
      >
        <defs>
          <linearGradient id={`bm-moon-grad-${variant}`} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor={isDark ? '#FFFFFF' : '#1677FF'} />
            <stop offset="55%" stopColor={isDark ? '#DCE8F5' : '#0B2545'} />
            <stop offset="100%" stopColor="#57D6FF" />
          </linearGradient>
        </defs>
        <rect
          width="64"
          height="64"
          rx="18"
          fill={isDark ? 'rgba(22, 119, 255, 0.16)' : '#061A2F'}
          stroke={isDark ? 'rgba(87, 214, 255, 0.35)' : 'rgba(22, 119, 255, 0.25)'}
          strokeWidth="1.5"
        />
        <ellipse
          cx="32"
          cy="34"
          rx="23"
          ry="9"
          stroke={accentColor}
          strokeOpacity="0.65"
          strokeWidth="1.8"
          transform="rotate(-22 32 34)"
        />
        <path
          d="M38.5 17.5A15 15 0 1 0 46.5 41.5A12 12 0 1 1 38.5 17.5Z"
          fill={`url(#bm-moon-grad-${variant})`}
        />
        <circle cx="49" cy="24" r="2.4" fill="#57D6FF" />
        <circle cx="19" cy="20" r="1.4" fill="#DCE8F5" fillOpacity="0.85" />
      </svg>

      {!collapsed && (
        <Flex vertical style={{ lineHeight: 1.15 }}>
          <Typography.Text
            style={{
              fontSize: 18,
              fontWeight: 700,
              letterSpacing: '-0.02em',
              color: titleColor,
            }}
          >
            Blue<span style={{ color: accentColor }}>Moon</span>
          </Typography.Text>
          {showSlogan && (
            <Typography.Text style={{ fontSize: 11, color: sloganColor, fontWeight: 500 }}>
              Smart Living – Better Management
            </Typography.Text>
          )}
        </Flex>
      )}
    </Flex>
  );
}

export default BlueMoonLogo;
