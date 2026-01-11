# OpenVPN Agent

Легковесный агент для удалённого управления OpenVPN сервером через REST API.
Работает в связке с Telegram-ботом для централизованного управления несколькими VPN-серверами.

## Возможности

- 🔐 Создание клиентских сертификатов
- 🗑️ Отзыв сертификатов
- 📋 Просмотр списка клиентов
- 📥 Скачивание .ovpn конфигураций
- 💓 Автоматическая регистрация у Telegram-бота
- 🔒 Защита API ключом

## Требования

- Java 21+
- OpenVPN, установленный через [openvpn-install.sh](https://github.com/angristan/openvpn-install)
- Публичный IP-адрес сервера

## Быстрый старт

### 1. Установка OpenVPN

```bash
curl -O https://raw.githubusercontent.com/angristan/openvpn-install/master/openvpn-install.sh
chmod +x openvpn-install.sh
sudo ./openvpn-install.sh
```

### 2. Установка агента
```bash
# Создаём директорию
sudo mkdir -p /opt/openvpn-agent
cd /opt/openvpn-agent

# Скачиваем jar (или собираем самостоятельно)
wget https://your-repo/openvpn-agent-1.0.0.jar -O agent.jar

# Генерируем API-ключ
API_KEY=$(openssl rand -hex 32)
echo "Ваш API-ключ: $API_KEY"
```

### 3. Конфигурация
   Создайте файл application.yml:

```yml
server:
port: 8443

agent:
name: "server-1"                          # Уникальное имя сервера
public-url: "https://YOUR_IP:8443"        # Публичный URL агента
api-key: "YOUR_GENERATED_API_KEY"         # API-ключ для защиты
openvpn-script: "/root/openvpn-install.sh"
clients-dir: "/root"

telegram:
bot-token: "YOUR_TELEGRAM_BOT_TOKEN"      # Токен Telegram-бота
bot-username: "@your_bot"                 # Username бота
registration-secret: "SHARED_SECRET"      # Общий секрет с ботом
heartbeat-interval-seconds: 30
```

### 4. Настройка systemd

```bash
cat > /etc/systemd/system/openvpn-agent.service << 'EOF'
[Unit]
Description=OpenVPN Agent
After=network.target openvpn.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/openvpn-agent
ExecStart=/usr/bin/java -jar agent.jar
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF
```

### 5. Запуск

```bash
sudo systemctl daemon-reload
sudo systemctl enable openvpn-agent
sudo systemctl start openvpn-agent

# Проверка статуса
sudo systemctl status openvpn-agent

# Просмотр логов
sudo journalctl -u openvpn-agent -f
```

### REST API
Все запросы (кроме /api/health) требуют заголовок X-API-Key.
| Метод  | Endpoint                   | Описание                          |
| ------ | -------------------------- | --------------------------------- |
| GET    | /api/health                | Проверка доступности              |
| GET    | /api/clients               | Список всех клиентов              |
| POST   | /api/clients/{name}        | Создать клиента, возвращает .ovpn |
| DELETE | /api/clients/{name}        | Отозвать сертификат клиента       |
| GET    | /api/clients/{name}/config | Скачать .ovpn файл                |

### Примеры запросов
```bash
# Проверка здоровья
curl http://localhost:8443/api/health

# Список клиентов
curl -H "X-API-Key: YOUR_KEY" http://localhost:8443/api/clients

# Создать клиента
curl -X POST -H "X-API-Key: YOUR_KEY" \
  http://localhost:8443/api/clients/username \
  --output username.ovpn

# Отозвать сертификат
curl -X DELETE -H "X-API-Key: YOUR_KEY" \
  http://localhost:8443/api/clients/username

# Скачать конфиг
curl -H "X-API-Key: YOUR_KEY" \
  http://localhost:8443/api/clients/username/config \
  --output username.ovpn

```
### Регистрация у бота
При запуске агент автоматически отправляет боту сообщение с регистрационными данными:

```text
🟢 REGISTER
secret:<registration-secret>
name:<server-name>
url:<public-url>
apikey:<api-key>
Каждые 30 секунд (настраивается) отправляется heartbeat:
```

```text
💓 HEARTBEAT
secret:<registration-secret>
name:<server-name>
Бот использует эти данные для:

Автоматического добавления сервера в реестр

Отслеживания онлайн-статуса серверов

Выполнения команд через REST API агента
```

### Сборка из исходников
```bash
# Клонируем репозиторий
git clone https://github.com/your-repo/openvpn-agent.git
cd openvpn-agent

# Собираем
./gradlew bootJar

# Результат
ls build/libs/openvpn-agent-1.0.0.jar
```

### Безопасность
API-ключ — все запросы к API защищены ключом

Registration Secret — предотвращает регистрацию посторонних агентов

HTTPS — рекомендуется настроить TLS (см. ниже)


### Настройка HTTPS (опционально)

```bash
# Генерируем самоподписанный сертификат
keytool -genkeypair -alias agent -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore keystore.p12 -validity 3650 \
  -storepass changeit
```

Добавьте в application.yml:

```yml
server:
  port: 8443
  ssl:
    enabled: true
    key-store: /opt/openvpn-agent/keystore.p12
    key-store-password: changeit
    key-store-type: PKCS12
```