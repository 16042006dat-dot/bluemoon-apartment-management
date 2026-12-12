import React from 'react';
import { Button, Card, Result, Typography } from 'antd';

/** Bắt lỗi giao diện để hiển thị thông báo rõ ràng thay vì màn hình trắng hoặc màn hình đen chữ đỏ. */
class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { error: null };
  }

  static getDerivedStateFromError(error) {
    return { error };
  }

  componentDidCatch(error) {
    // Giữ log nhẹ trong console cho mục đích kiểm tra khi cần
    console.error('Lỗi hiển thị giao diện:', error);
  }

  handleRetry = () => {
    this.setState({ error: null });
  };

  render() {
    if (this.state.error) {
      const detail = this.state.error?.message || 'Đã xảy ra lỗi không mong muốn trong quá trình hiển thị.';
      return (
        <Card style={{ margin: '24px auto', maxWidth: 640 }}>
          <Result
            status="error"
            title="Đã xảy ra lỗi hiển thị"
            subTitle={
              <div>
                <div>Chi tiết lỗi:</div>
                <Typography.Text type="danger" strong>
                  {detail}
                </Typography.Text>
              </div>
            }
            extra={[
              <Button key="retry" type="primary" onClick={this.handleRetry}>
                Thử tải lại mục này
              </Button>,
              <Button key="home" onClick={() => window.location.assign('/')}>
                Về trang chủ
              </Button>,
            ]}
          />
        </Card>
      );
    }
    return this.props.children;
  }
}

export default ErrorBoundary;
