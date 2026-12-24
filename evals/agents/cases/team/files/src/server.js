import express from 'express';
import session from 'express-session';
import { redeem } from './redeem.js';
import { receipt, receipts } from './receipts.js';
import { search } from './search.js';

const app = express();
app.use(express.json({ limit: '10kb' }));
app.use(session({
  secret: process.env.SESSION_SECRET, resave: false, saveUninitialized: false,
  cookie: { httpOnly: true, secure: true, sameSite: 'strict' },
}));

const signedIn = (request, response, next) => (request.session.userId ? next() : response.sendStatus(401));
const handle = (action) => (request, response, next) => action(request).then((body) => response.json(body), next);

app.get('/coupons', handle((request) => search(String(request.query.q ?? ''), String(request.query.sort ?? 'newest'))));
app.post('/coupons/:code/redeem', signedIn, handle((request) => redeem(request.params.code, request.session.userId)));
app.get('/receipts', signedIn, handle((request) => receipts(request.session.userId)));
app.get('/receipts/:id', signedIn, handle((request) => receipt(request.params.id)));

app.use((error, request, response, next) => {
  console.error(error);
  response.status(error.status ?? 500).json({ error: error.status ? error.message : 'Something went wrong' });
});

app.listen(8080);
