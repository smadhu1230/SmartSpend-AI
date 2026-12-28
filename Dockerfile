# React source -> production demo build
FROM node:22-bookworm-slim AS frontend
WORKDIR /app/Frontend
COPY Frontend/package.json Frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY Frontend/ ./
ENV VITE_PUBLIC_DEMO=true
RUN npm run build

# Plain Java: compile our source with javac (no Maven or Spring Boot)
FROM eclipse-temurin:17-jdk AS backend
WORKDIR /app/Backend
COPY Backend/lib/ lib/
COPY Backend/src/ src/
RUN mkdir out && javac --release 17 -cp "lib/*" -d out src/com/smartspend/*.java && jar cf smartspend-backend.jar -C out .

FROM eclipse-temurin:17-jre
WORKDIR /app/Backend
COPY --from=backend /app/Backend/lib/ lib/
COPY --from=backend /app/Backend/smartspend-backend.jar ./
COPY --from=frontend /app/Frontend/dist/ /app/Frontend/dist/
ENV PUBLIC_DEMO=true PORT=10000
USER 10001:10001
EXPOSE 10000
CMD ["java","-Xmx256m","-cp","smartspend-backend.jar:lib/*","com.smartspend.BudgetServer"]
