package dev.peanuts.ui;

import java.io.FileInputStream;
import java.io.InputStream;

/** JVM test runner for ZhCnCore (called by dm/tools/tests/test_zh_cn.py). */
public final class ZhCnJvmTest {
    public static void main(String[] args) throws Exception {
        if (args.length < 1) throw new IllegalArgumentException("usage: ZhCnJvmTest <zh_cn.tsv>");
        int count;
        try (InputStream in = new FileInputStream(args[0])) {
            count = ZhCnCore.load(in);
        }
        System.out.println("loaded " + count);
        for (int i = 1; i < args.length; i++) {
            System.out.println(ZhCnCore.tr(args[i]).replace("\n", "\\n"));
        }
    }
}
