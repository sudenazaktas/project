// Shared number formatting helpers so prices and balances render
// consistently across every component.

/** Formats a fiat value as "$12,345.67". */
export function formatMoney(value) {
  return Number(value).toLocaleString('en-US', {
    style: 'currency',
    currency: 'USD',
  });
}

/**
 * Formats a coin price: cheap coins (< $1) keep 4 decimals so their
 * fluctuations stay visible, everything else uses cents.
 */
export function formatPrice(value) {
  const n = Number(value);
  const decimals = n < 1 ? 4 : 2;
  return n.toLocaleString('en-US', {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  });
}

/** Formats a crypto quantity without meaningless trailing zeros. */
export function formatAmount(value) {
  return Number(value).toLocaleString('en-US', {
    maximumFractionDigits: 8,
  });
}
