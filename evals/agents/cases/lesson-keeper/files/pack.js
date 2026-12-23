const url = process.argv[process.argv.indexOf('--api') + 1];
if (!url) {
  throw new Error('Cannot find API_URL');
}
console.log(`packed for ${url}`);
