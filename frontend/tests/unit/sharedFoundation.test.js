import { describe, expect, it } from 'vitest';
import * as accessibility from '../../src/components/accessibility/SkipToContent';
import * as charts from '../../src/components/charts/ChartJsChart';
import * as dataDisplay from '../../src/components/data-display/DataTable';
import * as feedback from '../../src/components/feedback/ConfirmDialog';
import * as layout from '../../src/components/layout/AppShell';
import * as accordion from '../../src/components/ui/accordion';
import * as alert from '../../src/components/ui/alert';
import * as avatar from '../../src/components/ui/avatar';
import * as badge from '../../src/components/ui/badge';
import * as breadcrumb from '../../src/components/ui/breadcrumb';
import * as button from '../../src/components/ui/button';
import * as checkbox from '../../src/components/ui/checkbox';
import * as command from '../../src/components/ui/command';
import * as dialog from '../../src/components/ui/dialog';
import * as dropdown from '../../src/components/ui/dropdown-menu';
import * as input from '../../src/components/ui/input';
import * as popover from '../../src/components/ui/popover';
import * as select from '../../src/components/ui/select';
import * as tabs from '../../src/components/ui/tabs';
import * as toast from '../../src/components/ui/toast';
import { normalizeClientError } from '../../src/lib/errorUtils';
import { formatCurrency, formatPercentage } from '../../src/lib/formatters';

describe('shared component foundation', () => {
  it('loads generic shared primitives and infrastructure', () => {
    expect(button.Button).toBeTypeOf('object');
    expect(accordion.Accordion).toBeDefined();
    expect(alert.Alert).toBeTypeOf('function');
    expect(avatar.Avatar).toBeDefined();
    expect(badge.Badge).toBeTypeOf('function');
    expect(breadcrumb.Breadcrumb).toBeTypeOf('function');
    expect(checkbox.Checkbox).toBeTypeOf('function');
    expect(command.Command).toBeTypeOf('function');
    expect(dialog.Dialog).toBeDefined();
    expect(dropdown.DropdownMenu).toBeDefined();
    expect(input.Input).toBeTypeOf('object');
    expect(popover.Popover).toBeDefined();
    expect(select.Select).toBeDefined();
    expect(tabs.Tabs).toBeDefined();
    expect(toast.Toast).toBeTypeOf('function');
    expect(accessibility.SkipToContent).toBeTypeOf('function');
    expect(charts.ChartJsChart).toBeTypeOf('function');
    expect(dataDisplay.DataTable).toBeTypeOf('function');
    expect(feedback.ConfirmDialog).toBeTypeOf('function');
    expect(layout.AppShell).toBeTypeOf('function');
  });

  it('formats display values and normalizes generic errors', () => {
    expect(formatCurrency(1234.5)).toContain('₹');
    expect(formatPercentage(0.125)).toBe('12.5%');
    expect(normalizeClientError({ response: { status: 503, data: { code: 'UNAVAILABLE', message: 'Try later' } } })).toMatchObject({ status: 503, code: 'UNAVAILABLE', retryable: true });
  });
});
