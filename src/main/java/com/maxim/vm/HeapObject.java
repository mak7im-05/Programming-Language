package com.maxim.vm;

public abstract class HeapObject {
  private boolean marked = false;

  public boolean isMarked() {
    return marked;
  }

  public void mark() {
    this.marked = true;
  }

  public void unmark() {
    this.marked = false;
  }
}
