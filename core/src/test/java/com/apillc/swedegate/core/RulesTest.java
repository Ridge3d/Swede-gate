package com.apillc.swedegate.core;
public class RulesTest {
  public static void main(String[] args) {
    check(Rules.valid(29.0, -98.0, 500));
    check(!Rules.valid(Double.NaN, 0, 500));
    check(!Rules.valid(91, 0, 500));
    check(!Rules.valid(0, -181, 500));
    check(!Rules.valid(0, 0, 100));
    check(!Rules.valid(0, 0, 2001));
    check(Math.abs(Rules.meters(500) - 152.4f) < 0.001);
    check(Rules.canNotify(1, 0));
    check(!Rules.canNotify(2000, 1000));
    check(Rules.canNotify(301000, 1000));
    check(Rules.canNotify(1000, 2000));
    System.out.println("11 checks passed");
  }
  private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
}
