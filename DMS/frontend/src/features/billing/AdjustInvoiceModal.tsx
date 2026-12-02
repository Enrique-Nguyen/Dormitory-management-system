import { useMemo } from 'react'
import { App, Form } from 'antd'
import { EditOutlined } from '@ant-design/icons'
import { Alert, InputNumber, Modal, Select, TextArea } from '../../components'
import { validationFieldErrors } from '../crud/api'
import { billingUiLabels } from '../crud/resources'
import type { AdjustableInvoice } from '../../services/api/billing'
import { formatMoney } from '../../utils/format'
import { useAddInvoiceAdjustment } from './useBilling'

interface Props {
  invoiceId: number
  invoiceCode?: string
  totalAmount?: number
  adjustable: AdjustableInvoice[]
  open: boolean
  onClose: () => void
  onSuccess?: () => void
}

/** Hộp thoại thêm dòng điều chỉnh (FR-BIL-12); máy chủ kiểm lại mọi điều kiện và tổng không âm. */
export default function AdjustInvoiceModal({
  invoiceId,
  invoiceCode,
  totalAmount,
  adjustable,
  open,
  onClose,
  onSuccess,
}: Props) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const addAdjustment = useAddInvoiceAdjustment(invoiceId)
  const amount = Form.useWatch('amount', form) as number | undefined
  const options = useMemo(
    () =>
      adjustable.map((item) => ({
        value: item.id,
        label: `${item.code} · ${formatMoney(item.totalAmount)}`,
      })),
    [adjustable],
  )

  const handleSubmit = async () => {
    if (addAdjustment.isPending) return
    try {
      const values = await form.validateFields()
      await addAdjustment.mutateAsync({
        adjustsInvoiceId: values.adjustsInvoiceId,
        amount: values.amount,
        reason: String(values.reason).trim(),
      })
      message.success(billingUiLabels.adjustSaved(invoiceCode ?? ''))
      form.resetFields()
      onClose()
      onSuccess?.()
    } catch (error) {
      form.setFields(validationFieldErrors(error).map((issue) => ({ name: issue.field, errors: [issue.message] })))
    }
  }

  return (
    <Modal
      title={
        <span className="dms-modal-title">
          <EditOutlined className="dms-modal-title-icon" aria-hidden="true" />
          {billingUiLabels.adjustTitle}
        </span>
      }
      open={open}
      onCancel={() => { if (!addAdjustment.isPending) onClose() }}
      closable={!addAdjustment.isPending}
      mask={{ closable: !addAdjustment.isPending }}
      cancelButtonProps={{ disabled: addAdjustment.isPending }}
      onOk={handleSubmit}
      confirmLoading={addAdjustment.isPending}
      okText={billingUiLabels.adjustConfirm}
      cancelText={billingUiLabels.cancel}
      destroyOnHidden
    >
      <div className="dms-modal-summary">
        <div>
          <span className="dms-modal-summary-label">{billingUiLabels.invoiceTotal}</span>
          <strong className="dms-modal-summary-value">
            {totalAmount != null ? formatMoney(totalAmount) : '—'}
          </strong>
        </div>
        {!!invoiceCode && (
          <span className="dms-modal-summary-code">
            {billingUiLabels.invoiceCode}: <strong>{invoiceCode}</strong>
          </span>
        )}
      </div>

      <Alert type="info" showIcon title={billingUiLabels.adjustLead} />

      <Form form={form} layout="vertical" disabled={addAdjustment.isPending}>
        <Form.Item
          name="adjustsInvoiceId"
          label={billingUiLabels.adjustTarget}
          rules={[{ required: true, message: billingUiLabels.adjustTargetRequired }]}
        >
          <Select options={options} />
        </Form.Item>
        <Form.Item
          name="amount"
          label={billingUiLabels.adjustAmount}
          extra={
            amount != null && totalAmount != null
              ? `${billingUiLabels.adjustTotalAfter}: ${formatMoney(totalAmount + amount)}`
              : billingUiLabels.adjustAmountHint
          }
          rules={[
            { required: true, message: billingUiLabels.adjustAmountRequired },
            {
              validator: (_, value) =>
                value === 0 ? Promise.reject(new Error(billingUiLabels.adjustAmountRequired)) : Promise.resolve(),
            },
          ]}
        >
          <InputNumber precision={0} step={1000} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item
          name="reason"
          label={billingUiLabels.adjustReason}
          rules={[
            { required: true, whitespace: true, message: billingUiLabels.adjustReasonRequired },
            { max: 500, message: billingUiLabels.maxCharacters(500) },
          ]}
        >
          <TextArea rows={3} maxLength={500} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
