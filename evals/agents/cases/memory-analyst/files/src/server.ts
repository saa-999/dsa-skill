import { WebSocketServer, WebSocket } from 'ws';
import { prices, Price } from './prices';
import { recentQuotes } from './recent';

const clients = new Map<string, WebSocket>();
const server = new WebSocketServer({ port: 8080 });

server.on('connection', (socket, request) => {
  const id = request.headers['sec-websocket-key'] as string;
  clients.set(id, socket);

  prices.on('change', (price: Price) => {
    if (socket.readyState === WebSocket.OPEN) {
      recentQuotes.remember(price);
      socket.send(JSON.stringify(price));
    }
  });

  socket.on('close', () => {
    clients.delete(id);
  });
});
