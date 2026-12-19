FROM node:24-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY package.json package-lock.json* ./
RUN npm install --omit=dev
COPY src ./src
ENV PORT=3000
ENV DB_PATH=/data/yunzhangben.db
VOLUME ["/data"]
EXPOSE 3000
CMD ["node", "src/index.js"]
