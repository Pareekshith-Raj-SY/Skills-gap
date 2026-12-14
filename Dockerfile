FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY src ./src
COPY test ./test

RUN mkdir -p out out-test \
    && find src -name '*.java' > sources.txt \
    && javac -d out @sources.txt \
    && cp src/skillgap/web/style.css out/skillgap/web/ \
    && find test -name '*.java' > test-sources.txt \
    && javac -cp out -d out-test @test-sources.txt \
    && java -cp out:out-test skillgap.SkillGapTest \
    && rm sources.txt test-sources.txt

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/out ./out

ENV PORT=80
ENV DATA_DIR=/tmp/skill-gap-data
EXPOSE 80

CMD ["java", "-cp", "out", "skillgap.Main"]
