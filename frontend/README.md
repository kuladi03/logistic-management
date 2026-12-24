# Logistics management

## Start the services

Start the Config Server first from the project root:

```powershell
.\user-service\mvnw.cmd -f config-server\pom.xml spring-boot:run
```

Then start the services from the project root. They load their settings from the Config Server on port `8888`:

```powershell
.\user-service\mvnw.cmd -f user-service\pom.xml spring-boot:run
.\user-service\mvnw.cmd -f shipment-service\pom.xml spring-boot:run
.\user-service\mvnw.cmd -f warehouse-service\pom.xml spring-boot:run
```

Run each command in a separate terminal.

Set `MONGODB_URI` and `JWT_SECRET` in the environment before starting the services. `KAFKA_BOOTSTRAP_SERVERS` defaults to `localhost:9092`. Service ports can be overridden with `USER_SERVICE_PORT`, `SHIPMENT_SERVICE_PORT`, and `WAREHOUSE_SERVICE_PORT`. The Config Server's native file backend reads `./config-repo` from the project root; override it with `CONFIG_REPO` if needed. Client import URL can be changed with `CONFIG_SERVER_IMPORT`.

Configuration files are in `config-repo/{user-service,shipment-service,warehouse-service}.yml`. The Config Server endpoints are `/user-service/default`, `/shipment-service/default`, and `/warehouse-service/default`.

## Import shipments from CSV

An administrator can use **Import CSV** on the Shipments page, or send an authenticated multipart request to `POST /shipments/import/csv` with the CSV file in a form field named `file`. The shipment service processes every valid row through its normal shipment creation flow and returns counts plus row-level error messages.

Required CSV headers:

```csv
originWarehouseId,receiverFullName,receiverAddress,receiverCity,receiverState,receiverCountry,receiverPostalCode,weight
```

Each row must contain a valid warehouse UUID, integer postal code, and numeric shipment weight. The caller must have a valid bearer token, as with the existing shipment creation endpoint.
