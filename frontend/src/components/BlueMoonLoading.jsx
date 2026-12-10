import { Flex, Typography } from 'antd';

/**
 * Màn hình loading độc quyền BlueMoon: biểu tượng mặt trăng bạc xoay cùng vòng quỹ đạo.
 */
function BlueMoonLoading({ tip = 'BlueMoon is loading...', minHeight = 280 }) {
  return (
    <Flex vertical align="center" justify="center" gap={16} style={{ minHeight, width: '100%' }}>
      <div style={{ position: 'relative', width: 58, height: 58 }}>
        <div
          style={{
            position: 'absolute',
            inset: 0,
            borderRadius: '50%',
            border: '2px solid rgba(22, 119, 255, 0.16)',
            borderTopColor: '#1677FF',
            borderRightColor: '#57D6FF',
            animation: 'bmOrbitRotate 1.1s linear infinite',
          }}
        />
        <svg
          width="32"
          height="32"
          viewBox="0 0 64 64"
          style={{ position: 'absolute', top: 13, left: 13 }}
          aria-hidden="true"
        >
          <path
            d="M38.5 14A18 18 0 1 0 49 44A14 14 0 1 1 38.5 14Z"
            fill="#0B2545"
          />
          <circle cx="48" cy="20" r="3" fill="#57D6FF" />
        </svg>
      </div>
      <Typography.Text style={{ color: '#8190A5', fontWeight: 500, fontSize: 13.5 }}>
        {tip}
      </Typography.Text>
    </Flex>
  );
}

export default BlueMoonLoading;
