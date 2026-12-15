# 多阶段构建 - Vue3 前端（context 为项目根）
FROM node:20-alpine AS builder
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm config set registry https://registry.npmmirror.com \
    && if [ -f package-lock.json ]; then \
         npm ci --no-audit --no-fund --prefer-offline; \
       else \
         npm install --no-audit --no-fund --prefer-offline --no-save=false; \
       fi
COPY frontend/ ./
RUN npm run build

FROM nginx:1.25-alpine
LABEL maintainer="PretechEM"
LABEL description="PretechEM 管理前端"

ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

COPY --from=builder /build/dist /usr/share/nginx/html
COPY deploy/nginx/default.conf /etc/nginx/conf.d/default.conf
COPY deploy/nginx/nginx.conf /etc/nginx/nginx.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
