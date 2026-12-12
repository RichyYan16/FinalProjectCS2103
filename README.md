# Stock strategy backtester

Spring Boot REST backend for importing historical stock prices and comparing trading strategies. Running the packaged application requires Java 17 or newer; Maven 3.6.3 or newer is only needed to rebuild it from source.

## Run

```sh
java -jar target/final-project-1.0-SNAPSHOT.jar
```

The API runs at `http://localhost:8080`, and the browser interface is available at `http://localhost:8080/`. To rebuild the JAR from source, run `mvn clean package`.

## Deploy to Vercel

This repository includes a root `Dockerfile` for Vercel's beta [Container Runtime](https://vercel.com/docs/functions/runtimes/container). In Vercel, import the repository with the **repository root** as the Root Directory, select the **Container** framework if it is not detected automatically, and deploy. The container builds the Spring Boot JAR and listens on Vercel's `PORT`. When using the CLI with an existing project, select the Container framework with `vercel project update --framework container --yes`, then deploy with `vercel`.

After deployment, check `https://<your-deployment>/api/health`; it should return `{"status":"UP"}`. Open `https://<your-deployment>/` for the interface. A Vercel 404 usually means the project is not using the repository root or Container framework; confirm both in the Vercel project settings and redeploy.

**Important:** Vercel's Container Runtime is in beta, and this app keeps uploaded datasets only in process memory. Vercel may route consecutive requests to different instances or stop an instance, so an uploaded dataset may not be available to a later backtest. This setup is suitable for checking that the app starts, but reliable public use needs persistent/shared dataset storage (or a single persistent Java host). Vercel's request and execution limits also apply.

## Deploy to a web server

The backend and browser interface are served by the same Spring Boot process. For a basic deployment, use a Linux virtual machine or managed Java host with Java 17 installed:

1. Push this repository to a Git host the server can access, then clone it on the server. If you need the repository's original cleaned-data CSVs, install Git LFS and run `git lfs pull`; those files are not needed to run the app because users can upload CSVs.
2. Install Maven 3.6.3 or newer and build the executable JAR from the repository root:
   ```sh
   mvn clean package
   ```
3. Start the app, keeping it running under the host's process manager:
   ```sh
   java -jar target/final-project-1.0-SNAPSHOT.jar
   ```
   Spring Boot listens on port 8080 by default. If the host assigns a different listening port, set the `SERVER_PORT` environment variable to that port. Check `http://<server-address>:8080/api/health` (or the configured port) for `{"status":"UP"}` and open `http://<server-address>:8080/` for the interface.
4. For a public site, put a reverse proxy such as Nginx or the hosting provider's HTTPS proxy in front of port 8080, configure a domain and TLS certificate, and allow inbound web traffic only through that proxy. Do not expose the Java port directly to the public internet when a proxy is available.

Datasets are held only in application memory: they disappear when the process restarts and are not shared across multiple app instances. Use a single instance for this basic deployment. The API has no authentication or access control, so do not expose it publicly with sensitive data; add authentication and persistent storage before using it as a production service. Configure the host's memory and request timeouts for the CSV upload limits documented above.

## Import historical prices

Upload one CSV per symbol. The filename determines its symbol: `AAPL.csv` becomes `AAPL`. Required columns are `Date,Open,High,Low,Close,Volume` (case insensitive); extra columns such as `Adj Close` are accepted. Dates use `yyyy-MM-dd`, prices must be finite and positive, volume must be a nonnegative integer, and high/low must contain the open and close. Prices should use one consistent adjustment convention; splits and dividends are not adjusted by the backend.

Rows are sorted by date and exact duplicates are removed. Conflicting duplicate dates, missing values, invalid prices, and malformed files reject the entire import, with an error message. Upload limits are 100 files, 20 MB per file, and 100 MB per request.

```sh
curl -F "files=@examples/synthetic/ALPHA.csv" -F "files=@examples/synthetic/BETA.csv" http://localhost:8080/api/datasets
```

The response contains an `id` and each symbol's row count and available dates. The example files contain generated prices for exercising the API, not real market data. The repository's original cleaned-data CSVs are Git LFS pointers until you run `git lfs pull`; pointer imports return a descriptive error.

Datasets are stored in memory until deletion or application shutdown. No database or account setup is required.

## Run a backtest

Use the returned dataset ID:

```sh
curl -H "Content-Type: application/json" -d @backtest.json http://localhost:8080/api/backtests
```

Example `backtest.json`:

```json
{
  "datasetId": "replace-with-imported-dataset-id",
  "strategy": "MACHINE_LEARNING",
  "symbols": ["ALPHA", "BETA"],
  "trainingEndDate": "2024-03-10",
  "startDate": "2024-03-11",
  "endDate": "2024-04-29",
  "initialCash": 10000,
  "costRate": 0.001,
  "maxHoldings": 2,
  "regularization": 0.01,
  "learningRate": 0.01,
  "iterations": 2000
}
```

`strategy` is `BUY_AND_HOLD`, `MOVING_AVERAGE`, or `MACHINE_LEARNING`. Omit `symbols` to select all imported symbols. Every selected symbol needs at least one price before the evaluation start and one within the evaluation period.

Optional settings and defaults:

| Setting | Default | Meaning |
| --- | --- | --- |
| initialCash | 10000 | Virtual starting cash |
| costRate | 0.001 | Fee on traded notional on both purchases and sales |
| shortWindow | 5 | Short moving-average window in price bars |
| longWindow | 20 | Long moving-average window; must exceed shortWindow |
| maxHoldings | 5 | Maximum positive-prediction ML holdings |
| regularization | 0.01 | Ridge penalty, excluding the intercept |
| learningRate | 0.01 | Gradient descent step size, at most 0.1 |
| iterations | 2000 | Gradient descent iterations, at most 10000 |

ML requires `trainingEndDate < startDate` and at least 30 training examples after the 20-bar feature lookback. Training work is limited to 100 million sample-iterations per request. Other strategies do not require training settings.

The response contains `result` and `buyAndHold`, evaluated over the same dates with the same cash and transaction cost. Both include:

- `dates` and `values`: aligned portfolio series for a future chart
- `trades`: execution date, symbol, side, fractional shares, fill price, and fee
- `initialCash`, `finalValue`, `totalReturn`, and `maxDrawdown`
- `totalFees`, final `cash`, and `holdings`

Returns and drawdowns are fractions: `0.1` means 10%. Costs on the first evaluation day count toward returns and drawdown. Open positions are marked at the last available close, without forced liquidation at the end.

## Simulation rules

Strategies see only completed historical bars. Signals formed after a close execute at the next available opening price for that symbol. A symbol without a bar cannot trade on that date; its existing holding retains its last close for valuation. Unfilled orders stay queued until an opening price is available, or a newer strategy target replaces them. The manually implemented `LinkedQueue<T>` stores pending orders.

Portfolios are long-only and use fractional shares. Sales execute before purchases; purchases are scaled to available cash after fees. There is no leverage, slippage, interest, dividend cash flow, or short selling.

Buy and hold allocates equally once, using history before the evaluation start, and retains those shares. The moving-average strategy holds equal weights in symbols whose short average exceeds their long average, otherwise holding cash. It updates targets after each close.

The ML strategy trains once on earlier data, then keeps the model fixed during evaluation. Each example predicts the next close-to-close return from 1-, 5-, and 20-bar returns, price relative to the 20-bar average, and 20-return sample volatility. Both the feature bar and the target bar must be on or before the training cutoff. Standardization statistics are fitted only on training examples. Ridge regression minimizes mean squared error plus an L2 penalty using batch gradient descent. A manual binary max-heap ranks positive predictions; selected stocks receive weights proportional to inverse historical volatility, with a small volatility floor.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | /api/health | Application health |
| GET | /api/strategies | Accepted strategy identifiers |
| POST | /api/datasets | Multipart import using repeated `files` fields |
| GET | /api/datasets | List imported datasets |
| GET | /api/datasets/{id} | Dataset metadata |
| DELETE | /api/datasets/{id} | Delete a dataset |
| POST | /api/backtests | Run a strategy and buy-and-hold comparison |

Validation errors return HTTP 400 with a Problem Detail JSON body. Missing datasets return 404 and oversized uploads return 413.

## Tests

JUnit covers queue order and iteration, heap ranking, indicator arithmetic, synthetic regression and regularization, CSV validation and deduplication, fees and cash constraints, next-open execution, first-day performance, future-data isolation, and multipart/API workflows for all three strategies.

Sources are in the `cs2103` package. `DataCleaning` and `DataSampler` remain available as standalone utilities; API imports validate incoming data directly and do not depend on a local cleaned-data directory.

## Final project design

This project is a stock-strategy backtester with a browser interface and a Spring Boot API. The following map shows where the course requirements appear in the implementation:

| Requirement | Example in this project |
| --- | --- |
| Class inheritance and abstract class | `TradingStrategy` is abstract; `BuyHold`, `MovingAverage`, and `MachineLearningStrategy` extend it. |
| Interface | `PredictionModel` is implemented by `RidgeRegression`. |
| Inner class | `LinkedQueue<T>.Node` is a private non-static inner class. |
| Method overloading | `Backtester.run` and `Portfolio.rebalance` have overloaded forms. |
| Method overriding | Strategy subclasses implement `getStrategyName` and `targetWeights`; `LinkedQueue` implements `iterator`. |
| ArrayList or LinkedList | `MaxHeap` stores its heap elements in an `ArrayList`. |
| Manually implemented queue or stack | `LinkedQueue<T>` implements FIFO enqueue/dequeue operations using linked nodes. |
| Hash map | `DatasetStore` indexes datasets with a `ConcurrentHashMap`. |
| Manually implemented tree or heap | `MaxHeap<T>` implements max-heap insertion and removal without using a library heap. |
| Generic type | `LinkedQueue<T>` and `MaxHeap<T>` are generic data structures. |
| Iterator | `LinkedQueue<T>` implements `Iterable<T>` and provides an iterator. |
| Anonymous class or lambda | The project uses lambdas for collection operations and an anonymous iterator in `LinkedQueue`. |
| GUI and event-driven programming | `src/main/resources/static/index.html` provides the browser UI; its JavaScript handles upload, selection, and backtest button events. |
| JUnit test suite | `src/test/java/cs2103` tests core logic, data sampling, and API behavior. |

The backend uses encapsulated model classes, validates imported data and request values, and translates common failures into HTTP error responses. Javadocs describe the Java types and members.

## Challenges

A major challenge was applying concepts learned in class to a complete program, while also learning additional technologies independently and integrating them into one working application.

## Team contributions

- **Richard:** data cleaning, moving-average strategy, ridge regression, max heap, and Spring Boot backend.
- **Abhi:** buy-and-hold strategy, backtesting engine, and browser frontend.

## AI use

We mainly used AI for checking over our work, since in retrospect, we were really ambitious with a project like this. We used AI to format this Readme for us, along with helping us brainstorm what specific things to include in the Readme. As far as the code, we primarily used AI to assist us with the routing between the front and backends, since we had never worked with Springboot previously, and learned that it was the best choice for a Java frontend. Aside from this, we used AI primarily to make sure we stayed on track with the project, essentially so that we wouldn't accidentally forget an important method down the line or go off track from our initial plan. Finally, we used it to help us write cohesive unit tests to make sure our methods worked as we wanted them to. Overall, we used AI to stay on track with the project and our documentation like the Readme. All of the ideas for the project, such as the backtesting strategies used, the specific architecture of the app, and the final product was our own work and planning, alongside the code implementation for our models.

## External references

- [Tablesaw](https://github.com/jtablesaw/tablesaw) — Java data-frame library used by the standalone data-cleaning and sampling utilities.
- [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/) — CSV parsing library used to read and validate uploaded price files.
- [Spring Boot Reference](https://docs.spring.io/spring-boot/reference/) — reference for the web application and REST API framework.
- [JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/) — reference for the project's automated Java tests.
