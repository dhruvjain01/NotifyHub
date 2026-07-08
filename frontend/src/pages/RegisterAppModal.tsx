import { useState, type FormEvent } from 'react';
import { Modal } from '@/components/ui/Modal';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { registerApplication } from '@/api/applicationApi';
import { useToast } from '@/components/toast/useToast';
import type { RegisterAppResponse } from '@/api/types';

interface RegisterAppModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: (response: RegisterAppResponse) => void;
}

interface FormErrors {
  name?: string;
  defaultSender?: string;
}

export function RegisterAppModal({ isOpen, onClose, onSuccess }: RegisterAppModalProps) {
  const { showToast } = useToast();

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [defaultSender, setDefaultSender] = useState('');
  const [errors, setErrors] = useState<FormErrors>({});
  const [loading, setLoading] = useState(false);

  const validate = (): boolean => {
    const newErrors: FormErrors = {};

    if (!name.trim()) {
      newErrors.name = 'Application name is required';
    } else if (name.length > 128) {
      newErrors.name = 'Name must be at most 128 characters';
    }

    if (defaultSender.length > 255) {
      newErrors.defaultSender = 'Default sender must be at most 255 characters';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();

    if (!validate()) return;

    setLoading(true);
    try {
      const response = await registerApplication({
        name: name.trim(),
        description: description.trim() || undefined,
        defaultSender: defaultSender.trim() || undefined,
      });
      resetForm();
      onSuccess(response);
      onClose();
    } catch (err: unknown) {
      const error = err as { code?: string; message?: string };
      if (error.code === 'DUPLICATE_NAME' || error.message?.toLowerCase().includes('duplicate')) {
        showToast({ type: 'error', message: 'An application with this name already exists' });
      } else {
        showToast({ type: 'error', message: error.message || 'Failed to register application' });
      }
    } finally {
      setLoading(false);
    }
  };

  const resetForm = () => {
    setName('');
    setDescription('');
    setDefaultSender('');
    setErrors({});
  };

  const handleClose = () => {
    resetForm();
    onClose();
  };

  return (
    <Modal isOpen={isOpen} onClose={handleClose} title="Register Application">
      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          id="app-name"
          label="Application Name *"
          value={name}
          onChange={(e) => setName(e.target.value)}
          error={errors.name}
          placeholder="My Application"
          maxLength={128}
          disabled={loading}
        />

        <Input
          id="app-description"
          label="Description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          placeholder="Optional description"
          disabled={loading}
        />

        <Input
          id="app-default-sender"
          label="Default Sender"
          value={defaultSender}
          onChange={(e) => setDefaultSender(e.target.value)}
          error={errors.defaultSender}
          placeholder="noreply@example.com"
          maxLength={255}
          disabled={loading}
        />

        <div className="flex justify-end gap-3 pt-2">
          <Button type="button" variant="secondary" onClick={handleClose} disabled={loading}>
            Cancel
          </Button>
          <Button type="submit" loading={loading}>
            Register
          </Button>
        </div>
      </form>
    </Modal>
  );
}
