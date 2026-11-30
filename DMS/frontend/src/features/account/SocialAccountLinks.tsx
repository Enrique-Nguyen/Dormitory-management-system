import { useState } from 'react'
import { Alert, Button, Card } from '../../components/ui/Surface'
import { socialProviderLabels, type SocialProvider } from '../../constants/authorization'
import { roleProfile } from '../../constants/navigation'
import {
  linkedAccountsUrl,
  linkSocialAccount,
  socialLinkResult,
  socialProviders,
} from '../../services/api/auth'
import { errorMessage } from '../../utils/errorMessages'
import { useMe } from './useMe'

/** Người đã đăng nhập tự gắn Google/Microsoft; chỉ hiện khi môi trường có cấu hình nhà cung cấp. */
export default function SocialAccountLinks() {
  const { data: me } = useMe()
  const [busy, setBusy] = useState<SocialProvider | null>(null)
  const [error, setError] = useState<string | null>(null)

  if (!me || socialProviders.length === 0) return null

  async function link(provider: SocialProvider) {
    setBusy(provider)
    setError(null)
    try {
      await linkSocialAccount(provider, roleProfile[me!.role])
    } catch (failure) {
      setError(errorMessage(failure))
      setBusy(null)
    }
  }

  return (
    <Card title="Đăng nhập bằng tài khoản liên kết" style={{ marginBottom: 12 }}>
      <p>
        Liên kết một lần, sau đó có thể đăng nhập bằng nút tương ứng ở trang đăng nhập. Đặt
        lại mật khẩu sẽ gỡ các liên kết này.
      </p>
      {socialLinkResult && (
        <Alert
          type={socialLinkResult.status === 'success' ? 'success' : 'warning'}
          showIcon
          title={
            socialLinkResult.status === 'success'
              ? `Đã liên kết ${socialProviderLabels[socialLinkResult.provider]}.`
              : `Chưa liên kết được ${socialProviderLabels[socialLinkResult.provider]}. Bạn có thể thử lại.`
          }
          style={{ marginBottom: 12 }}
        />
      )}
      {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 12 }} />}
      <div className="flex flex-wrap items-center gap-2">
        {socialProviders.map((provider) => (
          <Button
            key={provider}
            loading={busy === provider}
            disabled={busy !== null}
            onClick={() => void link(provider)}
          >
            Liên kết {socialProviderLabels[provider]}
          </Button>
        ))}
        <a href={linkedAccountsUrl()} target="_blank" rel="noreferrer">
          Xem hoặc hủy liên kết
        </a>
      </div>
    </Card>
  )
}
