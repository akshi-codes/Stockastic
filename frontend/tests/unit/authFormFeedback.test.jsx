import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { FieldMessage, FormAlert } from '../../src/features/identity/components/AuthFormFeedback';

describe('auth form feedback', () => {
  it('reserves the form alert slot even when there is no error', () => {
    const empty = renderToStaticMarkup(<FormAlert id="alert" message="" announcement="Ready." />);
    const filled = renderToStaticMarkup(<FormAlert id="alert" message="Your email, mobile number, or password is incorrect." />);
    const slotClass = (html) => html.match(/data-form-alert="true" class="([^"]+)"/)?.[1];
    expect(slotClass(empty)).toContain('min-h-[4.5rem]');
    expect(slotClass(empty)).toBe(slotClass(filled));
    expect(empty).toContain('class="sr-only">Ready.');
    expect(filled).toContain('Your email, mobile number, or password is incorrect.');
  });

  it('keeps field message height stable and prefers errors over helper text', () => {
    const helper = renderToStaticMarkup(<FieldMessage id="f" helper="Use 12–128 characters." />);
    const error = renderToStaticMarkup(<FieldMessage id="f" helper="Use 12–128 characters." message="Password must be at least 12 characters." />);
    expect(helper).toContain('min-h-6');
    expect(helper).toContain('Use 12–128 characters.');
    expect(error).toContain('Password must be at least 12 characters.');
    expect(error).not.toContain('Use 12–128 characters.');
  });
});
