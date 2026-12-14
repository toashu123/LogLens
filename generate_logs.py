import json
import random
import time
import urllib.request
import urllib.error

from getpass import getpass
from datetime import datetime, timedelta, timezone


# LogLens ingestion endpoints.
BASE_URL = "http://localhost:8080/api/logs"
BATCH_URL = "http://localhost:8080/api/logs/batch"

# Maximum batch size supported by the backend.
MAX_BATCH_SIZE = 100


SERVICES = [
    "payment-service",
    "user-service",
    "order-service",
    "notification-service"
]

LOGGERS = [
    "PaymentController",
    "PaymentService",
    "UserService",
    "OrderProcessor",
    "NotificationService"
]

LEVELS = ["INFO", "DEBUG", "WARN", "ERROR", "TRACE"]

MESSAGES = {
    "INFO": [
        "Request processed successfully",
        "Database connection established",
        "User authenticated successfully",
        "Payment completed successfully"
    ],
    "DEBUG": [
        "Processing incoming request",
        "Validating payment details",
        "Fetching user information"
    ],
    "WARN": [
        "Payment retry initiated",
        "Response time exceeded threshold",
        "Low memory warning"
    ],
    "ERROR": [
        "Payment processing failed",
        "Database connection error",
        "Unable to process user request"
    ],
    "TRACE": [
        "Entering service method",
        "Exiting service method",
        "Executing database query"
    ]
}


def generate_log(index, base_time):
    """Generate one log in the required LogLens format."""

    level = random.choice(LEVELS)

    timestamp = base_time + timedelta(seconds=index)

    exception_type = None
    stack_trace = None

    # Add exception details to ERROR logs.
    if level == "ERROR":
        exception_type = random.choice([
            "SQLException",
            "NullPointerException",
            "RuntimeException"
        ])

        stack_trace = (
            "PaymentService.processPayment(PaymentService.java:45)"
        )

    return {
        "timestamp": timestamp.isoformat().replace("+00:00", "Z"),
        "level": level,
        "service": random.choice(SERVICES),
        "logger": random.choice(LOGGERS),
        "message": random.choice(MESSAGES[level]),
        "exceptionType": exception_type,
        "stackTrace": stack_trace
    }


def send_request(url, payload, api_key):
    """Send a JSON request using the project's API key."""

    data = json.dumps(payload).encode("utf-8")

    request = urllib.request.Request(
        url,
        data=data,
        headers={
            "Content-Type": "application/json",
            "X-API-Key": api_key
        },
        method="POST"
    )

    with urllib.request.urlopen(request, timeout=30) as response:
        return response.status


def ingest_individually(logs, api_key):
    """Send every log using a separate HTTP request."""

    successful = 0
    failed = 0
    requests_sent = 0

    for index, log_data in enumerate(logs):

        try:
            status = send_request(BASE_URL, log_data, api_key)
            requests_sent += 1

            if 200 <= status < 300:
                successful += 1

        except urllib.error.HTTPError as error:
            requests_sent += 1
            failed += 1
            print(f"HTTP Error {error.code}: {error.read().decode()}")

        except Exception as error:
            requests_sent += 1
            failed += 1
            print(f"Request failed: {error}")

        if (index + 1) % 100 == 0:
            print(f"Processed {index + 1}/{len(logs)} logs")

    return successful, failed, requests_sent


def ingest_in_batches(logs, api_key, batch_size):
    """Send multiple logs together using the batch endpoint."""

    successful = 0
    failed = 0
    requests_sent = 0

    # Divide logs into smaller batches.
    for start in range(0, len(logs), batch_size):

        batch = logs[start:start + batch_size]

        try:
            status = send_request(BATCH_URL, batch, api_key)
            requests_sent += 1

            if 200 <= status < 300:
                successful += len(batch)
            else:
                failed += len(batch)

        except urllib.error.HTTPError as error:
            requests_sent += 1
            failed += len(batch)

            print(
                f"Batch failed: HTTP {error.code} - "
                f"{error.read().decode()}"
            )

        except Exception as error:
            requests_sent += 1
            failed += len(batch)

            print(f"Batch request failed: {error}")

        print(
            f"Processed {min(start + batch_size, len(logs))}"
            f"/{len(logs)} logs"
        )

    return successful, failed, requests_sent


def main():

    print("\n========== LOGLENS INGESTION PERFORMANCE TEST ==========")

    project_name = input("\nProject name: ").strip()

    # Read the API key without displaying it.
    api_key = getpass("Enter project API key: ").strip()

    if not api_key:
        print("API key cannot be empty.")
        return

    # Select ingestion mode.
    print("\nSelect ingestion mode:")
    print("1. Individual ingestion")
    print("2. Batch ingestion")

    mode = input("Enter choice (1/2): ").strip()

    if mode not in ["1", "2"]:
        print("Invalid choice.")
        return

    # Ask for the number of logs.
    try:
        total_logs = int(input("\nNumber of logs: "))

        if total_logs < 1:
            print("Enter at least one log.")
            return

    except ValueError:
        print("Invalid log count.")
        return

    # Configure batch size when batch mode is selected.
    batch_size = 1

    if mode == "2":

        try:
            batch_size = int(input("Batch size (maximum 100): "))

            if batch_size < 1 or batch_size > MAX_BATCH_SIZE:
                print("Batch size must be between 1 and 100.")
                return

        except ValueError:
            print("Invalid batch size.")
            return

    # Generate all logs before starting the timer.
    # This ensures generation time does not affect ingestion measurements.
    base_time = (
        datetime.now(timezone.utc)
        - timedelta(seconds=total_logs)
    )

    logs = [
        generate_log(index, base_time)
        for index in range(total_logs)
    ]

    print("\n========== STARTING INGESTION ==========")

    print(f"Project: {project_name}")
    print(f"Total logs: {total_logs}")
    print(f"Mode: {'Individual' if mode == '1' else 'Batch'}")

    if mode == "2":
        print(f"Batch size: {batch_size}")

    # Start measuring ingestion time.
    start_time = time.perf_counter()

    if mode == "1":

        successful, failed, requests_sent = ingest_individually(
            logs, api_key
        )

    else:

        successful, failed, requests_sent = ingest_in_batches(
            logs, api_key, batch_size
        )

    end_time = time.perf_counter()

    # Calculate performance metrics.
    elapsed_time = end_time - start_time

    throughput = (
        successful / elapsed_time
        if elapsed_time > 0 else 0
    )

    print("\n========== PERFORMANCE REPORT ==========")

    print(f"Project: {project_name}")
    print(f"Total logs: {total_logs}")
    print(f"Successful logs: {successful}")
    print(f"Failed logs: {failed}")
    print(f"HTTP requests sent: {requests_sent}")
    print(f"Total ingestion time: {elapsed_time:.3f} seconds")
    print(f"Throughput: {throughput:.2f} logs/second")

    print("\n========== TEST COMPLETED ==========")


if __name__ == "__main__":
    main()