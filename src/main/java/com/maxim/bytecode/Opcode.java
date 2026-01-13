package com.maxim.bytecode;

public enum Opcode {
  LDC_INT(1),
  LDC_LONG(2),
  LDC_STRING(3),
  LDC_TRUE(4),
  LDC_FALSE(5),
  LOAD(6),
  STORE(7),
  ADD(8),
  SUB(9),
  MUL(10),
  DIV(11),
  MOD(12),
  NOT(13),
  AND(14),
  OR(15),
  EQ(16),
  NE(17),
  LT(18),
  LE(19),
  GT(20),
  GE(21),
  JMP(22),
  JMP_FALSE(23),
  JMP_TRUE(24),
  CALL(25),
  RET(26),
  RET_VALUE(27),
  POP(28),
  DUP(29),
  PRINT(30),
  NEW_ARRAY(37),
  ARRAY_LOAD(38),
  ARRAY_STORE(39),
  ARRAY_LENGTH(40),
  NEW_ARRAY_DYN(41),
  ARRAY_SWAP(42);

  public final int code;

  Opcode(int code) {
    this.code = code;
  }

  public static Opcode fromCode(int code) {
    for (Opcode op : values()) {
      if (op.code == code) {
        return op;
      }
    }
    throw new IllegalArgumentException("Unknown opcode: " + code);
  }
}
