import { StarterTemplate } from '../api/types';

export const STARTER_TEMPLATES: StarterTemplate[] = [
  {
    id: 'welcome',
    label: 'Welcome Email',
    description: 'Onboarding email for new users',
    subject: 'Welcome to {{appName}}, {{name}}!',
    body: `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Welcome</title>
</head>
<body style="margin:0; padding:0; background-color:#f4f4f5; font-family:Arial, sans-serif;">
  <table width="100%" cellpadding="0" cellspacing="0" style="background-color:#f4f4f5; padding:40px 0;">
    <tr>
      <td align="center">
        <table width="600" cellpadding="0" cellspacing="0" style="background-color:#ffffff; border-radius:8px; overflow:hidden;">
          <tr>
            <td style="background-color:#4f46e5; padding:32px; text-align:center;">
              <h1 style="color:#ffffff; margin:0; font-size:24px;">Welcome to {{appName}}!</h1>
            </td>
          </tr>
          <tr>
            <td style="padding:32px;">
              <p style="font-size:16px; color:#374151; margin:0 0 16px;">Hi {{name}},</p>
              <p style="font-size:16px; color:#374151; margin:0 0 16px;">We're thrilled to have you on board. Your account has been successfully created and you're all set to get started.</p>
              <p style="font-size:16px; color:#374151; margin:0 0 24px;">Here are a few things you can do next:</p>
              <ul style="font-size:16px; color:#374151; margin:0 0 24px; padding-left:20px;">
                <li style="margin-bottom:8px;">Complete your profile</li>
                <li style="margin-bottom:8px;">Explore our features</li>
                <li style="margin-bottom:8px;">Check out the documentation</li>
              </ul>
              <table cellpadding="0" cellspacing="0" style="margin:0 auto;">
                <tr>
                  <td style="background-color:#4f46e5; border-radius:6px; padding:12px 24px;">
                    <a href="{{dashboardUrl}}" style="color:#ffffff; text-decoration:none; font-size:16px; font-weight:bold;">Get Started</a>
                  </td>
                </tr>
              </table>
            </td>
          </tr>
          <tr>
            <td style="padding:24px 32px; background-color:#f9fafb; text-align:center;">
              <p style="font-size:14px; color:#6b7280; margin:0;">© {{appName}}. All rights reserved.</p>
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`,
  },
  {
    id: 'order-confirmation',
    label: 'Order Confirmation',
    description: 'Purchase confirmation with order details',
    subject: 'Order #{{orderId}} confirmed',
    body: `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Order Confirmation</title>
</head>
<body style="margin:0; padding:0; background-color:#f4f4f5; font-family:Arial, sans-serif;">
  <table width="100%" cellpadding="0" cellspacing="0" style="background-color:#f4f4f5; padding:40px 0;">
    <tr>
      <td align="center">
        <table width="600" cellpadding="0" cellspacing="0" style="background-color:#ffffff; border-radius:8px; overflow:hidden;">
          <tr>
            <td style="background-color:#059669; padding:32px; text-align:center;">
              <h1 style="color:#ffffff; margin:0; font-size:24px;">Order Confirmed ✓</h1>
            </td>
          </tr>
          <tr>
            <td style="padding:32px;">
              <p style="font-size:16px; color:#374151; margin:0 0 16px;">Hi {{customerName}},</p>
              <p style="font-size:16px; color:#374151; margin:0 0 24px;">Thank you for your purchase! Your order has been confirmed and is being processed.</p>
              <table width="100%" cellpadding="0" cellspacing="0" style="background-color:#f9fafb; border-radius:6px; padding:20px; margin-bottom:24px;">
                <tr>
                  <td style="padding:8px 20px;">
                    <p style="font-size:14px; color:#6b7280; margin:0 0 4px;">Order Number</p>
                    <p style="font-size:18px; color:#111827; margin:0; font-weight:bold;">#{{orderId}}</p>
                  </td>
                </tr>
                <tr>
                  <td style="padding:8px 20px;">
                    <p style="font-size:14px; color:#6b7280; margin:0 0 4px;">Total Amount</p>
                    <p style="font-size:18px; color:#111827; margin:0; font-weight:bold;">{{total}}</p>
                  </td>
                </tr>
                <tr>
                  <td style="padding:8px 20px;">
                    <p style="font-size:14px; color:#6b7280; margin:0 0 4px;">Estimated Delivery</p>
                    <p style="font-size:18px; color:#111827; margin:0; font-weight:bold;">{{deliveryDate}}</p>
                  </td>
                </tr>
              </table>
              <table cellpadding="0" cellspacing="0" style="margin:0 auto;">
                <tr>
                  <td style="background-color:#059669; border-radius:6px; padding:12px 24px;">
                    <a href="{{trackingUrl}}" style="color:#ffffff; text-decoration:none; font-size:16px; font-weight:bold;">Track Your Order</a>
                  </td>
                </tr>
              </table>
            </td>
          </tr>
          <tr>
            <td style="padding:24px 32px; background-color:#f9fafb; text-align:center;">
              <p style="font-size:14px; color:#6b7280; margin:0;">If you have questions about your order, contact our support team.</p>
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`,
  },
  {
    id: 'password-reset',
    label: 'Password Reset',
    description: 'Password reset link email',
    subject: 'Reset your password',
    body: `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Password Reset</title>
</head>
<body style="margin:0; padding:0; background-color:#f4f4f5; font-family:Arial, sans-serif;">
  <table width="100%" cellpadding="0" cellspacing="0" style="background-color:#f4f4f5; padding:40px 0;">
    <tr>
      <td align="center">
        <table width="600" cellpadding="0" cellspacing="0" style="background-color:#ffffff; border-radius:8px; overflow:hidden;">
          <tr>
            <td style="background-color:#dc2626; padding:32px; text-align:center;">
              <h1 style="color:#ffffff; margin:0; font-size:24px;">Password Reset</h1>
            </td>
          </tr>
          <tr>
            <td style="padding:32px;">
              <p style="font-size:16px; color:#374151; margin:0 0 16px;">Hi {{name}},</p>
              <p style="font-size:16px; color:#374151; margin:0 0 16px;">We received a request to reset the password for your account. Click the button below to set a new password:</p>
              <table cellpadding="0" cellspacing="0" style="margin:24px auto;">
                <tr>
                  <td style="background-color:#dc2626; border-radius:6px; padding:12px 24px;">
                    <a href="{{resetLink}}" style="color:#ffffff; text-decoration:none; font-size:16px; font-weight:bold;">Reset Password</a>
                  </td>
                </tr>
              </table>
              <p style="font-size:14px; color:#6b7280; margin:0 0 16px;">This link will expire in {{expiryHours}} hours. If you didn't request a password reset, you can safely ignore this email.</p>
              <p style="font-size:14px; color:#6b7280; margin:0;">For security, do not forward this email to anyone.</p>
            </td>
          </tr>
          <tr>
            <td style="padding:24px 32px; background-color:#f9fafb; text-align:center;">
              <p style="font-size:14px; color:#6b7280; margin:0;">If you're having trouble with the button, copy and paste this link into your browser:</p>
              <p style="font-size:12px; color:#4f46e5; margin:8px 0 0; word-break:break-all;">{{resetLink}}</p>
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`,
  },
];
