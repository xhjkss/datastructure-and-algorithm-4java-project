package com.xhj;

import com.xhj.BTree.BTree;
import org.junit.Test;

/**
 * BTreeTest
 *
 * @author XJks
 * @description 测试B树
 */

public class BTreeTest {
    @Test
    public void testPut() {
        BTree bTree = new BTree(3);
        for (int i = 1; i < 50; i++) {
            bTree.put(i, "value" + i);
            System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
            bTree.visualize();
        }
    }

    @Test
    public void testDelete() {
        BTree bTree = new BTree(3);
        for (int i = 1; i < 30; i++) {
            bTree.put(i, "value" + i);
        }
        bTree.visualize();
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        bTree.delete(1);
        bTree.visualize();
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        bTree.delete(12);
        bTree.visualize();
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
        bTree.delete(25);
        bTree.visualize();
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------------------------\n\n\n");
    }
}
