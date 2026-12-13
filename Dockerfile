FROM node:20-alpine
WORKDIR /app
COPY web ./web
CMD ["node", "web/server.js"]
