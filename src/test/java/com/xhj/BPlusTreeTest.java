package com.xhj;

import com.xhj.BPlusTree.BPlusTree;
import org.junit.Test;

/**
 * BTreeTest
 *
 * @author XJks
 * @description 测试B树
 */
public class BPlusTreeTest {
    @Test
    public void testPut() {
        BPlusTree<Integer, String> tree = new BPlusTree<>(2);
        for (int i = 1; i < 50; i++) {
            tree.put(i, "value" + i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            tree.visualize();
        }
    }

    @Test
    public void testPut1() {
        BPlusTree<Integer, String> tree = new BPlusTree<>(2);
        for (int i = 1; i < 29; i++) {
            tree.put(i, "value" + i);
//            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
//            tree.visualize();
        }

        tree.sequentialScan();
        tree.visualize();
    }
}
