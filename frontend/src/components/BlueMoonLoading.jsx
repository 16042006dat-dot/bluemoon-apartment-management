import { Flex, Typography } from 'antd';

/**
 * Màn hình loading độc quyền BlueMoon (5-Star Edition): trăng khuyết xoay cùng quỹ đạo vàng kim.
 */
function BlueMoonLoading({ tip = 'BlueMoon is loading...', minHeight = 280 }) {
  return (
    <Flex vertical align="center" justify="center" gap={16} style={{ minHeight, width: '100%' }}>
      <div style={{ position: 'relative', width: 60, height: 60 }}>
        <div
          style={{
            position: 'absolute',
            inset: 0,
            borderRadius: '50%',
            border: '2px solid rgba(212, 175, 55, 0.2)',
            borderTopColor: '#D4AF37',
            borderRightColor: '#1D4ED8',
            animation: 'bmOrbitRotate 1.1s linear infinite',
          }}
        />
        <svg
          width="32"
          height="32"
          viewBox="0 0 64 64"
          style={{ position: 'absolute', top: 14, left: 14 }}
          aria-hidden="true"
        >
          <path d="M38.5 14A18 18 0 1 0 49 44A14 14 0 1 1 38.5 14Z" fill="#0B1E38" />
          <circle cx="48" cy="20" r="3" fill="#D4AF37" />
        </svg>
      </div>
      <Typography.Text style={{ color: '#5C677D', fontWeight: 500, fontSize: 13.5 }}>
        {tip}
      </Typography.Text>
    </Flex>
  );
}

export default BlueMoonLoading;
