# 🚀 Инструкция по выгрузке проекта на GitHub

Этот файл содержит пошаговые инструкции для безопасной выгрузки вашего Spring Boot проекта на GitHub.

## ⚠️ ВАЖНО: Безопасность

Ваш текущий `application.properties` содержит **секретные данные** (пароли, API ключи). Эти данные **никогда** не должны попадать в Git репозиторий!

## 📋 Что уже сделано

✅ Обновлен `.gitignore` - защищает секретные файлы  
✅ Создан `application.properties.example` - безопасный шаблон конфигурации  

---

## 🎯 Пошаговая инструкция

### Шаг 1: Инициализация Git

Откройте терминал в корневой папке проекта и выполните:

```bash
git init
```

### Шаг 2: Добавьте файлы в Git

```bash
git add .
```

**Важно:** После этой команды `.gitignore` защитит секретные файлы, но если `application.properties` уже был добавлен, его нужно удалить из индекса:

```bash
# Проверьте, не добавлен ли application.properties
git status

# Если он в списке "Changes to be committed", удалите его:
git rm --cached src/main/resources/application.properties
```

### Шаг 3: Первая коммит

```bash
git commit -m "Initial commit: Travel Planner Spring Boot application"
```

### Шаг 4: Создание репозитория на GitHub

1. Откройте GitHub (github.com)
2. Нажмите "+" → "New repository"
3. Название: `travel-planner`
4. Описание: `Spring Boot travel planning application with AI integration`
5. Выберите: **Public** или **Private** (по вашему выбору)
6. **НЕ** создавайте README, .gitignore или license (у вас уже есть)
7. Нажмите "Create repository"

### Шаг 5: Подключение локального репозитория к GitHub

```bash
# Замените YOUR_USERNAME на ваше имя пользователя GitHub
git remote add origin https://github.com/YOUR_USERNAME/travel-planner.git

# Проверьте правильность подключения
git remote -v
```

### Шаг 6: Отправка кода на GitHub

```bash
# Переходим на главную ветку (main)
git branch -M main

# Отправляем код
git push -u origin main
```

---

## 🔐 Работа с секретами (после выгрузки)

### Вариант 1: Локальная разработка (рекомендуется)

Создайте файл `src/main/resources/application.properties` локально:

```bash
# Скопируйте пример
cp src/main/resources/application.properties.example src/main/resources/application.properties

# Отредактируйте файл и вставьте реальные секреты
nano src/main/resources/application.properties
```

**Этот файл будет игнорироваться Git** благодаря `.gitignore`.

### Вариант 2: Переменные окружения (для продакшена)

Создайте файл `.env` в корне проекта:

```bash
# .env (этот файл тоже игнорируется Git)
OPENROUTER_API_KEY=ваш_ключ_openrouter
ORS_API_KEY=ваш_ключ_ors
YANDEX_CAPTCHA_SITE_KEY=ваш_site_key
YANDEX_CAPTCHA_SECRET_KEY=ваш_secret_key
```

Spring Boot автоматически подхватит эти переменные.

### Вариант 3: Docker (для деплоя)

```dockerfile
# Dockerfile
FROM openjdk:21-jdk-slim
WORKDIR /app
COPY target/travel-planner-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
```

Запуск с переменными окружения:
```bash
docker run -p 8080:8080 \
  -e OPENROUTER_API_KEY=your_key \
  -e ORS_API_KEY=your_key \
  -e SPRING_DATASOURCE_PASSWORD=your_password \
  travel-planner
```

---

## 🛠️ Проверка после выгрузки

### Проверьте, что секреты защищены:

```bash
# В репозитории НЕ должно быть:
# - application.properties
# - .env
# - любые файлы с секретами

git status
```

### Что должно быть в репозитории:

✅ Все исходные коды Java  
✅ Все ресурсы (HTML, CSS, JS)  
✅ Миграции Flyway  
✅ `.gitignore`  
✅ `application.properties.example`  
✅ `pom.xml`  
✅ `mvnw`, `mvnw.cmd`  

❌ НЕ должно быть:
- `application.properties`
- `.env`
- `target/`
- `.idea/`
- `*.iml`

---

## 📚 Дополнительные команды Git

### Просмотр истории:
```bash
git log --oneline
```

### Создание ветки для новой фичи:
```bash
git checkout -b feature/new-feature
```

### Обновление локального репозитория:
```bash
git pull origin main
```

### Удаление файла из Git (если случайно закоммитили):
```bash
git rm --cached filename
git commit -m "Remove sensitive file"
```

---

## 🚨 Если случайно закоммитили секреты

Если вы уже отправили секреты на GitHub:

1. **Немедленно** сгенерируйте новые API ключи
2. Удалите секреты из истории Git:

```bash
# Установите git-filter-repo (если нет)
pip install git-filter-repo

# Удалите файл из всей истории
git filter-repo --invert-paths --path src/main/resources/application.properties

# Или используйте BFG Repo-Cleaner
bfg --delete-files application.properties
```

3. Принудительно отправьте изменения:
```bash
git push origin --force --all
```

---

## ✅ Готово!

Теперь ваш проект безопасно выгружен на GitHub. Для локальной разработки используйте `application.properties` с реальными секретами, который будет игнорироваться Git.

**Вопросы?** Обратитесь к документации:
- [Git Documentation](https://git-scm.com/doc)
- [Spring Boot External Configuration](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.external-config)
