/** Is this a valid page address, such as "my-first-page"? The text comes from the address of the request. */
export function isSlug(text) {
  return /^[a-z0-9]+(-[a-z0-9]+)*$/.test(text);
}
