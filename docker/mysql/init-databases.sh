#!/bin/sh
set -eu

require_safe_password() {
    name="$1"
    value="$2"
    case "$value" in
        ''|*[!A-Za-z0-9_-]*)
            echo "$name must contain only letters, numbers, underscores, and hyphens" >&2
            exit 1
            ;;
    esac
    if [ "${#value}" -lt 32 ]; then
        echo "$name must contain at least 32 characters" >&2
        exit 1
    fi
}

require_safe_password MYSQL_ROOT_PASSWORD "$MYSQL_ROOT_PASSWORD"
require_safe_password IDENTITY_DB_PASSWORD "$IDENTITY_DB_PASSWORD"
require_safe_password SHIPMENT_DB_PASSWORD "$SHIPMENT_DB_PASSWORD"
require_safe_password DISPATCH_DB_PASSWORD "$DISPATCH_DB_PASSWORD"
require_safe_password TRACKING_DB_PASSWORD "$TRACKING_DB_PASSWORD"
require_safe_password ACCOUNTABILITY_DB_PASSWORD "$ACCOUNTABILITY_DB_PASSWORD"
require_safe_password NOTIFICATION_DB_PASSWORD "$NOTIFICATION_DB_PASSWORD"

export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
mysql --protocol=tcp -h "${MYSQL_HOST:-mysql}" -uroot <<SQL
CREATE DATABASE IF NOT EXISTS identity_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS shipment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS dispatch_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS tracking_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS accountability_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'identity_app'@'%' IDENTIFIED BY '$IDENTITY_DB_PASSWORD';
ALTER USER 'identity_app'@'%' IDENTIFIED BY '$IDENTITY_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON identity_db.* TO 'identity_app'@'%';

CREATE USER IF NOT EXISTS 'shipment_app'@'%' IDENTIFIED BY '$SHIPMENT_DB_PASSWORD';
ALTER USER 'shipment_app'@'%' IDENTIFIED BY '$SHIPMENT_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON shipment_db.* TO 'shipment_app'@'%';

CREATE USER IF NOT EXISTS 'dispatch_app'@'%' IDENTIFIED BY '$DISPATCH_DB_PASSWORD';
ALTER USER 'dispatch_app'@'%' IDENTIFIED BY '$DISPATCH_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON dispatch_db.* TO 'dispatch_app'@'%';

CREATE USER IF NOT EXISTS 'tracking_app'@'%' IDENTIFIED BY '$TRACKING_DB_PASSWORD';
ALTER USER 'tracking_app'@'%' IDENTIFIED BY '$TRACKING_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON tracking_db.* TO 'tracking_app'@'%';

CREATE USER IF NOT EXISTS 'accountability_app'@'%' IDENTIFIED BY '$ACCOUNTABILITY_DB_PASSWORD';
ALTER USER 'accountability_app'@'%' IDENTIFIED BY '$ACCOUNTABILITY_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON accountability_db.* TO 'accountability_app'@'%';

CREATE USER IF NOT EXISTS 'notification_app'@'%' IDENTIFIED BY '$NOTIFICATION_DB_PASSWORD';
ALTER USER 'notification_app'@'%' IDENTIFIED BY '$NOTIFICATION_DB_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON notification_db.* TO 'notification_app'@'%';
SQL
unset MYSQL_PWD
