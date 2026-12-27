# Сборка и проверка

Запускайте команды из корня репозитория. Готовые модели и текстуры хранятся в Git. При обычной сборке Python-пакеты для генерации графики не нужны.

## Общие проверки

```sh
tools/test.sh
```

Нужны Bash, Java и javac версии 8 или новее. Тест перебирает каталог, проверяет файлы моделей и симулирует серверную последовательность каждой атаки с движущейся целью.

## Forge 1.7.10

Для Gradle 9.2.0 используйте JDK 25. Укажите установленный JDK 8 как toolchain, например через `org.gradle.java.installations.paths` в пользовательском gradle.properties. Используется RetroFuturaGradle 2.0.6. Если в облаке установлен mc-gradle, скрипт автоматически выберет его.

```sh
legacy/gradlew build
legacy/gradlew runServer -PserverSmoke
```

Для серверного теста используйте свой файл принятого EULA в `legacy/build/check-world/eula.txt`. Смотрите строку `ECHO_FORGE_PASS 73 world spawns and NBT restores`. Тест выполняется в отдельном мире и останавливает сервер. Для установки берите JAR без суффикса dev из `legacy/build/libs`.

## Fabric 26.4.1

Нужны Python 3, curl и JDK 25. Задайте JAVA25_HOME или JAVA_HOME. Сборка сверяет SHA-256 зависимостей из `modern/dependencies.json`. Клиент Minecraft и API используются для компиляции и не включаются в мод.

```sh
python3 modern/build.py
python3 modern/smoke.py /path/to/flat-server-classpath /path/to/eula.txt
```

Второй запуск требует каталог с распакованным JAR сервера Minecraft 26.4.1, его библиотеками и Fabric Loader 0.20.1 с зависимостями на одном уровне. Используйте существующий EULA своего сервера. Тест создаёт временный каталог с модом, API и EULA, компилирует отдельный проверочный мод и дважды запускает KnotServer на loopback со случайным портом. Проверяет каждый ID. Ожидаются строки `Spawn 73` и `Reload 73`. Установочный JAR остаётся в `modern/build`.

Оба выделенных сервера должны напечатать `ECHO_WORKBENCH_PASS 184 recipes, 10 blanks, 435 grids`. В проверке задействованы настоящие диспетчеры рецептов, включая ванильные. Исходники из `common/smoke`, `legacy/src/smoke`, `modern/smoke` не упаковываются в игровые JAR.

## Изменение моделей и приёмов

Установите NumPy и Pillow. Для подписей галереи используется DejaVu Sans. Генератор каталога читает главы проекта и таблицу характеристик в tools/catalog.py.

```sh
python3 tools/catalog.py
python3 tools/content.py
python3 tools/shrine_art.py
python3 tools/relic_art.py
python3 tools/sculpts.py
python3 tools/choreography.py
python3 tools/manuscript.py
python3 tools/preview.py
python3 tools/guide.py
tools/test.sh
```

Команда `python3 tools/preview.py --folios` собирает [автономный альбом](ART_DIRECTION.md#альбом) в `build/art`. Для распространения упакуйте содержимое этой папки целиком со вложенными каталогами. Экспортёр поз и просмотрщик не входят в JAR. Для сборки мода повторная генерация ресурсов не требуется.

Можно пересобрать только выбранные модели командой `python3 tools/sculpts.py thor hel`. После правок проверьте вид спереди и сбоку, замах, попадание и возврат в игре. Серверный тест не проверяет визуальное совпадение.

В GitHub Actions проверка Check both editions запускается вручную. Она проверяет общий каталог и компилирует обе версии. Серверные тесты выполняются отдельно в локальной среде.
