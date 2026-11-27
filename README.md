# NeuroPump — Android-обёртка (APK)

Нативная оболочка WebView вокруг веб-сборки NeuroPump. Вся логика (игры, экраны, прогресс) —
в веб-сборке, которую CI забирает с сервера перед билдом (по умолчанию с https://neuropump.duckdns.org,
адрес меняется переменной `NEUROPUMP_WEB_URL`). Приложение работает офлайн; сеть нужна только для API
(рейтинг, проверка Premium по коду привязки).

## Как собрать APK бесплатно (GitHub Actions)

1. Репозиторий: https://github.com/ivasy66/neuropump-android
2. Запушь в `main` (или Actions → Build NeuroPump APK → Run workflow).
3. Через ~5 минут в артефактах задания будет `neuropump-apk` — готовый app-debug.apk.

Условие: веб-приложение уже задеплоено на сервер (install.sh из neuropump-bot уже подставил URL API в index.html).

## Релизная подпись (для RuStore)

RuStore требует APK, подписанный ключом разработчика:

```bash
keytool -genkey -v -keystore neuropump-release.keystore -alias neuropump \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 neuropump-release.keystore   # результат → секрет RELEASE_KEYSTORE_BASE64
```

Секреты репозитория: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS=neuropump`.
Workflow сам соберёт подписанный `app-release.apk` и положит в артефакт `neuropump-release-apk`.
Ключ храни в двух местах (плюс облако) — потеряешь, обновлять приложение в магазине будет нельзя.

## Публикация в RuStore

1. Консоль разработчика: https://console.rustore.ru — регистрация бесплатная.
2. Новое приложение → загрузи подписанный APK → заполни карточку (название NeuroPump,
   описание, скриншоты, иконка уже внутри APK).
3. Модерация обычно 1–3 дня. После публикации ссылка вида https://www.rustore.ru/catalog/app/ru.tenzathirty.neuropump.

## Как это работает у пользователя

- Установил APK → входной тест → ежедневные тренировки.
- Premium 499 ₽ навсегда: экран Premium показывает личный код → пользователь отправляет
  его боту @neuropump_bot (/bind <код>), оплачивает по СБП, админ подтверждает →
  приложение подхватывает Premium автоматически (опрос каждые 20 сек).

## Примечания

- Иконка — адаптивная векторная (тема Android 13 поддерживается), фиолетовый фон + монограмма NP. minSdk 26.
- Версия приложения: versionCode/versionName в `app/build.gradle` — бампать при каждой публикации.
