package sky.mobile;

// All session callbacks run on the main thread. A stopped or replaced turn cannot act.
final class Gate {
  private int generation;
  boolean running;

  void start() {
    generation++;
    running = true;
  }

  int next() {
    return ++generation;
  }

  boolean valid(int ticket) {
    return running && ticket == generation;
  }

  void stop() {
    running = false;
    generation++;
  }
}
