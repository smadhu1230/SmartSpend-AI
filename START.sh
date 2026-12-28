#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/Backend"
java -cp 'smartspend-backend.jar:lib/*' com.smartspend.BudgetServer
