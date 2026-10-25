import { useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Button from '../common/Button';
import Dialog from '../common/Dialog';
import { remixDesign } from '../../services/community';
import { getApiErrorMessage, getApiFieldErrors } from '../../utils/apiError';
import './CommunityDialog.css';

const REMIX_NAME_MAX_LENGTH = 150;

function RemixDialog({ design, onClose, onUnauthorized }) {
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [fieldError, setFieldError] = useState('');
  const [formError, setFormError] = useState('');
  const [pending, setPending] = useState(false);
  const pendingRef = useRef(false);

  const handleSubmit = async (event) => {
    event.preventDefault();

    const trimmedName = name.trim();
    if (trimmedName.length > REMIX_NAME_MAX_LENGTH) {
      setFieldError(`Remix name cannot exceed ${REMIX_NAME_MAX_LENGTH} characters.`);
      return;
    }
    if (pendingRef.current) return;

    pendingRef.current = true;
    setPending(true);
    setFieldError('');
    setFormError('');

    try {
      const created = await remixDesign(design.id, trimmedName);

      if (!created || created.id == null) {
        setFormError(
          'The remix was created, but its design id was missing from the response. Open My Designs to find the copy.',
        );
        return;
      }

      onClose();
      navigate(`/design-studio?designId=${created.id}`);
    } catch (error) {
      if (error.response?.status === 401) {
        onUnauthorized();
        return;
      }

      const apiFieldErrors = getApiFieldErrors(error, ['name']);
      if (apiFieldErrors.name) {
        setFieldError(apiFieldErrors.name);
      } else if (error.response?.status === 404) {
        setFormError(
          'This design is no longer available in the community. Close this dialog and refresh the feed.',
        );
      } else {
        setFormError(getApiErrorMessage(error));
      }
    } finally {
      pendingRef.current = false;
      setPending(false);
    }
  };

  return (
    <Dialog title="Remix this design" eyebrow="Community remix" onClose={onClose}>
      <p className="cm-remix__context">
        On <strong>{design.name}</strong>
        {design.username ? ` by @${design.username}` : ''}
      </p>

      <p className="cm-remix__note">
        CustomMarket will create a <strong>private copy</strong> of this design on your account
        and open it in the Design Studio. The original design is not changed.
      </p>

      <form className="cm-remix__form" onSubmit={handleSubmit} noValidate>
        <label className="cm-remix__label" htmlFor="remix-name">
          Remix name <span>(optional)</span>
        </label>
        <input
          id="remix-name"
          className={`cm-remix__input ${fieldError ? 'is-invalid' : ''}`.trim()}
          type="text"
          value={name}
          onChange={(event) => {
            setName(event.target.value);
            setFieldError('');
            setFormError('');
          }}
          maxLength={REMIX_NAME_MAX_LENGTH}
          placeholder={`${design.name} (Remix)`}
          disabled={pending}
          autoFocus
          aria-invalid={Boolean(fieldError)}
          aria-describedby={fieldError ? 'remix-name-error' : 'remix-name-hint'}
        />
        <div className="cm-remix__hint-row">
          <p className="cm-remix__hint" id="remix-name-hint">
            Leave blank to use the suggested name.
          </p>
          <span className="cm-remix__counter">
            {name.length}/{REMIX_NAME_MAX_LENGTH}
          </span>
        </div>
        {fieldError && (
          <p className="cm-remix__error" id="remix-name-error" role="alert">
            {fieldError}
          </p>
        )}
        {formError && (
          <p className="cm-remix__error" role="alert">
            {formError}
          </p>
        )}

        <div className="cm-remix__actions">
          <Button type="submit" variant="primary" disabled={pending}>
            {pending ? 'Creating remix…' : 'Create private remix'}
          </Button>
          <Button variant="ghost" onClick={onClose} disabled={pending}>
            Cancel
          </Button>
        </div>
      </form>
    </Dialog>
  );
}

export default RemixDialog;
