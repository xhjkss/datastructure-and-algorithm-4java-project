package com.xhj.RBTree;

/**
 * RBTree
 *
 * @author XJks
 * @description 红黑树
 */

public class RBTree<K extends Comparable, V> {

    /**
     * 自定义异常
     */
    static private class RBTreeException extends RuntimeException {
        public RBTreeException(String message) {
            super(message);
        }
    }

    /**
     * 红黑树结点中的键值对。
     * <p/>
     * B树的结点中存储的是键值对。
     * 通过键访问值。
     *
     * @param <K> - 键类型
     * @param <V> - 值类型
     */
    private static class Entry<K extends Comparable, V> {
        private K key;
        private V value;

        public Entry(K k, V v) {
            this.key = k;
            this.value = v;
        }

        public K getKey() {
            return key;
        }

        public V getValue() {
            return value;
        }

        public void setValue(V value) {
            this.value = value;
        }

        @Override
        public String toString() {
            return key + ":" + value;
        }
    }

    private static class RBTreeNode<K extends Comparable, V> {
        // 红色用0表示
        private static int RED = 0;
        // 黑色用1表示
        private static int BLACK = 1;
        // 结点颜色
        private int color = RED;
        // 结点元素
        private Entry<K, V> entry;
        // 父亲结点
        private RBTreeNode<K, V> parent;
        // 左孩子结点
        private RBTreeNode<K, V> leftChild;
        // 右孩子结点
        private RBTreeNode<K, V> rightChild;

        // 判断结点是否是叶子结点
        public boolean isLeaf() {
            return leftChild == null && rightChild == null;
        }

        // 获取父结点
        public RBTreeNode<K, V> getParent() {
            return parent;
        }

        // 判断结点是否是父结点的左孩子
        public boolean isLeftChild() {
            return parent != null && parent.leftChild == this;
        }

        // 判断结点是否是父结点的右孩子
        public boolean isRightChild() {
            return parent != null && parent.rightChild == this;
        }

        public RBTreeNode(Entry<K, V> entry, RBTreeNode<K, V> parent) {
            this.entry = entry;
            this.parent = parent;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("RBTreeNode{");
            sb.append("entry=").append(entry);
            sb.append(", color=").append(color == RED ? "RED" : "BLACK");
            sb.append(", parent=").append(parent == null ? "null" : parent.entry);
            sb.append(", leftChild=").append(leftChild == null ? "null" : leftChild.entry);
            sb.append(", rightChild=").append(rightChild == null ? "null" : rightChild.entry);
            sb.append('}');
            return sb.toString();
        }
    }

    // 根结点
    private RBTreeNode<K, V> root;

    // 结点个数
    private int size = 0;

    // 返回红黑树结点数量
    public int size() {
        return size;
    }

    // 判断红黑树是否为空
    public boolean isEmpty() {
        return size == 0;
    }

    // 红黑树清空操作，设置root结点为空，树中相关结点的清理操作由JVM进行GC
    public void clear() {
        root = null;
        size = 0;
    }

    public V put(K key, V value) {
        if (key == null || value == null) {
            throw new RBTreeException("插入元素不能为空");
        }
        // 如果树为空，则直接插入根结点
        if (isEmpty()) {
            root = new RBTreeNode<>(new Entry<K, V>(key, value), null);
            root.color = RBTreeNode.BLACK;
            size++;
            return null;
        }

        // 插入结点
        Entry<K, V> oldEntry = insert(root, new Entry<K, V>(key, value));
        return oldEntry == null ? null : oldEntry.getValue();
    }


    /**
     * TODO:
     *     1.从根结点出发插入对应元素，这里不使用递归方式，而是使用循环方式，因为递归会导致栈溢出
     *     2.该方法只考虑插入元素，不考虑红黑树性质的维护
     *
     * @param rootNode
     * @param entry
     * @return
     */
    private Entry<K, V> insert(RBTreeNode<K, V> rootNode, Entry<K, V> entry) {
        // 待插入结点的父亲结点
        RBTreeNode<K, V> parent = null;
        RBTreeNode<K, V> currentNode = rootNode;
        // 找到插入位置
        while (currentNode != null) {
            parent = currentNode;
            if (entry.getKey().compareTo(currentNode.entry.getKey()) < 0) {
                currentNode = currentNode.leftChild;
            } else if (entry.getKey().compareTo(currentNode.entry.getKey()) > 0) {
                currentNode = currentNode.rightChild;
            } else {
                // 如果元素已经存在，则直接覆盖元素
                V oldValue = currentNode.entry.getValue();
                currentNode.entry.setValue(entry.getValue());
                entry.setValue(oldValue);
                return entry;
            }
        }
        // 创建新结点
        RBTreeNode<K, V> newNode = new RBTreeNode<>(entry, parent);
        if (entry.getKey().compareTo(parent.entry.getKey()) < 0) {
            parent.leftChild = newNode;
        } else {
            parent.rightChild = newNode;
        }
        size++;
        // 维护红黑树性质
        adjustAfterInsertIfNecessary(newNode);
        return null;
    }

    /**
     * @param key
     * @return
     */
    public V remove(K key) {
        /**
         * TODO:红黑树本质其实是一颗2-3-4树(即4阶B树)
         *      1.聚焦黑色结点，将黑色结点及其红色子结点看成一个整体，这个整体就是4阶B树的一个结点，其中黑色结点是核心关键字，上溢或下溢时都只会对黑色结点进行移动
         *      2.通过上面一句话分析，红黑树变成4阶B树后，主要有4大类结点：
         *        (1) 黑色结点没有红色子结点，整体记为：黑
         *        (2) 黑色结点只有右侧红色子结点，整体记为：黑-红
         *        (3) 黑色结点只有左侧红色子结点，整体记为：红-黑
         *        (4) 黑色结点有左右红色子结点，整体记为：红-黑-红
         *      3.通过上面分析，红黑树的删除操作可以类似看成是4阶B树的删除操作
         *      4.红黑树的删除跟二叉树的删除类似，如果删除的是分支结点，则需要找到对应前驱或后继结点，交换关键字后删除对应前驱或后继结点。如果删除的是叶子结点，则直接删除对应结点。总之，红黑树的删除操作是通过删除叶子结点来实现的。
         *      5.因为红黑树的实际删除动作是在叶子结点中进行的，所以执行删除动作时，我们主要聚焦对应删除位置叶子结点的对应4阶B树结点，这样删除操作就可以分为4大类
         *        (1) 删除位置对应的4阶B树结点为"黑"
         *            a.如果该位置的结点是根结点，可以直接删除。否则就需要调整后再删除，因为该结点的关键字数量为1，删除操作会导致该结点的关键字数量不满足B树性质。
         *            b.如果该位置的结点不是根结点，且有兄弟结点，且兄弟结点是黑色结点，且兄弟结点对应的B树结点关键字数量大于1，则可以向兄弟结点借一个关键字，删除后仍能保持红黑树性质。
         *            c.如果该位置的结点不是根结点，且有兄弟结点，且兄弟结点是黑色结点，且兄弟结点对应的B树结点关键字数量等于1，则需要合并当前结点和兄弟结点及其父结点，删除对应关键字后，父结点变黑，兄弟结点变红，然后向上传递下溢信号，因为父结点原来的位置已经没有关键字了，可能会导致父结点的关键字数量不满足B树性质，所以需要继续向上调整修复树形结构(主要操作是对父结点原来位置的空栋结点进行调整)
         *        (2) 删除位置对应的4阶B树结点为"黑-红"
         *            直接删除其中的红色结点，删除后仍能保持红黑树性质。
         *        (3) 删除位置对应的4阶B树结点为"红-黑"
         *            直接删除其中的红色结点，删除后仍能保持红黑树性质。
         *        (4) 删除位置对应的4阶B树结点为"红-黑-红"
         *            直接删除旗帜的某一红色结点，删除后仍能保持红黑树性质。
         */

        // 判断key是否为空
        if (key == null) {
            throw new RBTreeException("键为空");
        }
        // 如果树为空，则直接返回
        if (isEmpty()) {
            return null;
        }


        // 找到查找待删除结点的位置
        RBTreeNode<K, V> currentNode = root;
        boolean findFlag = false;
        while (currentNode != null) {
            if (key.compareTo(currentNode.entry.getKey()) < 0) {
                currentNode = currentNode.leftChild;
            } else if (key.compareTo(currentNode.entry.getKey()) > 0) {
                currentNode = currentNode.rightChild;
            } else {
                // 如果元素已经存在，则返回
                findFlag = true;
                break;
            }
        }

        // 如果元素不存在，则返回null
        if (!findFlag) {
            return null;
        }

        // 类似二叉树删除操作一样，找到对应结点的前驱或后继结点，然后交换对应值，然后删除对象变为前驱或后继结点
        while (!currentNode.isLeaf()) {
            RBTreeNode<K, V> predecessorNode = findPredecessorNode(currentNode, key);
            RBTreeNode<K, V> successorNode = findSuccessorNode(currentNode, key);
            // 1.如果前驱结点存在，后继结点不存在
            if (predecessorNode != null && successorNode == null) {
                // 交换对应结点的entry
                swapEntry(currentNode, predecessorNode);
                // 删除对象变更为前驱结点
                currentNode = predecessorNode;
            } else if (predecessorNode == null && successorNode != null) {
                // 2.如果前驱结点不存在，后继结点存在
                // 交换对应结点的entry
                swapEntry(currentNode, successorNode);
                // 删除对象变更为前驱结点
                currentNode = successorNode;
            } else if (predecessorNode != null && successorNode != null) {
                // 3.如果前驱和后继结点都存在，任选一个结点进行交换
                // 默认选择前驱结点
                boolean enablePredecessor = true;
                if (enablePredecessor) {
                    // 3.1 选择前驱结点进行交换
                    // 交换对应结点的entry
                    swapEntry(currentNode, predecessorNode);
                    // 删除对象变更为前驱结点
                    currentNode = predecessorNode;
                } else {
                    // 3.2 选择后继结点进行交换
                    // 交换对应结点的entry
                    swapEntry(currentNode, successorNode);
                    // 删除对象变更为前驱结点
                    currentNode = successorNode;
                }
            } else {
                // 4.如果前驱和后继结点都不存在，该类情况不会出现，不会进入到这个代码块，因为在循环条件就已经判断了
                throw new RBTreeException("异常情况");
            }
        }

        // 1. 叶子结点是黑色结点，其对应的4阶B树结点只能是情况(1)"黑"，需要删除后进行调整
        if (currentNode.color == RBTreeNode.BLACK) {
            // 1.1 如果当前结点是根结点，则直接删除
            if (currentNode == root) {
                root = null;
                size--;
                return currentNode.entry.getValue();
            } else {
                // 1.2 处理删除的叶子结点(非根结点)是黑色结点的情况，因为该情况很复杂，需要单独处理。
                adjustBeforeRemoveByAskHelpToSibling(currentNode);
                RBTreeNode<K, V> parent = currentNode.parent;
                // 1.3 切断当前结点与父结点的关系
                if(currentNode.isLeftChild()){
                    // 1.3.1 当前结点是左孩子
                    parent.leftChild = null;
                    currentNode.parent = null;
                } else {
                    // 1.3.2 当前结点是右孩子
                    parent.rightChild = null;
                    currentNode.parent = null;
                }
                size--;
                return currentNode.entry.getValue();
            }
        } else {
            // 2. 叶子结点是红色结点，其对应的4阶B树结点可能是情况(2)"黑-红"，情况(3)"红-黑"，情况(4)"红-黑-红"，直接删除该结点即可
            RBTreeNode<K, V> parent = currentNode.getParent();
            // 切断当前结点与父结点的关系
            if (currentNode.isLeftChild()) {
                // 2.1 当前结点是左孩子
                parent.leftChild = null;
                currentNode.parent = null;
            } else {
                // 2.2 当前结点是右孩子
                parent.rightChild = null;
                currentNode.parent = null;
            }
            size--;
            return currentNode.entry.getValue();
        }
    }

    /**
     * 平衡删除操作，参考链接：https://blog.csdn.net/qq_40843865/article/details/102498310
     * 删除操作不推荐按照4阶B树的删除思想进行编码，因为情况太多太杂，不太好处理，所以我这里直接根据如何维护红黑树的性质进行删除
     * 1.情况1：删除后，以currentNode为根结点的子树黑高-1，为了维护红黑树的性质，需要在删除前向兄弟结点求助，使其当前结点的黑高+1，兄弟结点黑高不变，使其删除后仍然满足红黑树的性质。
     * 2.情况2：如果兄弟结点无能为力，则使兄弟结点黑高-1，目的转为使父结点代表的子树黑高+1
     * 3.情况3：如果处理到根结点，说明这个树的整体黑高-1，直接结束
     *
     * @param currentNode 需要调整的结点，当前结点一定是黑色结点
     */
    private void adjustBeforeRemoveByAskHelpToSibling(RBTreeNode<K, V> currentNode) {
        RBTreeNode<K, V> parent = currentNode.getParent();
        // 1. 如果当前结点是根结点，调整结束
        if (parent == null) {
            currentNode.color = RBTreeNode.BLACK;
            return;
        }

        // 2. 当前结点不是根结点，获取兄弟结点
        // 2.1 如果当前结点是左孩子，获取兄弟结点
        if(currentNode.isLeftChild()){
            // 获取右兄弟结点
            RBTreeNode<K, V> rightSiblingNode = parent.rightChild;
            // 2.1.1 如果兄弟结点是红色结点(说明父结点一定是黑色，且一定有两个黑色子结点)。左旋父结点，兄弟结点继承parent的颜色(黑色) -> 当前结点位置变为父结点，这个位置的黑高+1，兄弟结点原来位置的黑高不变 -> 但是父结点旋转下溢后，兄弟结点的某一黑子子结点会变成父结点的子结点，删除currentNode，黑高平衡被打破，仍然需要调整 -> 因为当前结点原来位置(现在的父结点位置)的黑高已经+1，所以我们现在需要对其-1后继续调整。根据该原因，我们可以发现旋转后的结果表现为parent不能新增直连黑色子结点(除currentNode外)
            if(rightSiblingNode.color == RBTreeNode.RED){
                // 左旋父结点
                leftRotate(parent);
                // 变色
                rightSiblingNode.color = RBTreeNode.BLACK;
                parent.color = RBTreeNode.RED;
                // 继续调整currentNode
                adjustBeforeRemoveByAskHelpToSibling(currentNode);
            } else {
                // 2.1.2 如果兄弟结点是黑色结点(父结点颜色未知，且兄弟结点可能有红色子结点，目的使借用红色结点和父结点变色使当前结点黑高+1)
                if (rightSiblingNode.leftChild != null && rightSiblingNode.leftChild.color == RBTreeNode.RED){
                    // 2.1.2.1 如果兄弟结点是黑色结点，且有左侧红色子结点。则右旋兄弟结点，左旋父结点，父结点变黑，左侧红色子结点继承parent的颜色 -> 当前结点位置的黑高+1，兄弟结点原来位置的黑高不变，parent没有新增直连黑色子结点 -> 调整结束
                    // 获取兄弟结点的左侧红色子结点
                    RBTreeNode<K, V> rightSiblingNode_leftChild = rightSiblingNode.leftChild;
                    // 右旋兄弟结点
                    rightRotate(rightSiblingNode);
                    // 左旋父结点
                    leftRotate(parent);
                    // 变色
                    rightSiblingNode_leftChild.color = parent.color;
                    parent.color = RBTreeNode.BLACK;
                    return;
                } else if (rightSiblingNode.rightChild != null && rightSiblingNode.rightChild.color == RBTreeNode.RED) {
                    // 2.1.2.2 如果兄弟结点是黑色结点，且有右侧红色子结点。则左旋父结点，父结点变黑，兄弟结点继承parent的颜色，右侧红色子结点继承兄弟结点的颜色(黑色) -> 当前结点位置的黑高+1，兄弟结点原来位置的黑高不变，parent没有新增直连黑色子结点 -> 调整结束
                    // 获取兄弟结点的右侧红色子结点
                    RBTreeNode<K, V> rightSiblingNode_rightChild = rightSiblingNode.rightChild;
                    // 左旋父结点
                    leftRotate(parent);
                    // 变色
                    rightSiblingNode.color = parent.color;
                    parent.color = RBTreeNode.BLACK;
                    rightSiblingNode_rightChild.color = RBTreeNode.BLACK;
                    return;
                }else {
                    // 2.1.2.3 如果兄弟结点是黑色结点，且没有红色子结点，则不能向兄弟结点借用结点使当前结点黑高+1，则兄弟结点需要与当前结点维持同一黑高，目的转为使父结点黑高+1。
                    // 2.1.2.3.1 如果兄弟结点是黑色结点，且没有红色子结点，且父结点颜色为红色。兄弟结点变红，父结点直接变为黑色 -> 父结点黑高+1 -> 调整结束
                    if(parent.color == RBTreeNode.RED){
                        // 变色
                        rightSiblingNode.color = RBTreeNode.RED;
                        parent.color = RBTreeNode.BLACK;
                        return;
                    }else {
                        // 2.1.2.3.2 如果兄弟结点是黑色结点，且没有右侧红色子结点，且父结点颜色为黑色。兄弟结点变红 -> 继续调整父结点
                        rightSiblingNode.color = RBTreeNode.RED;
                        // 继续向上调整
                        adjustBeforeRemoveByAskHelpToSibling(parent);
                    }
                }
            }
        }else {
            // 2.2 如果当前结点是右孩子，获取兄弟结点
            // 获取左兄弟结点
            RBTreeNode<K, V> leftSiblingNode = parent.leftChild;
            // 2.2.1 如果兄弟结点是红色结点(说明父结点一定是黑色，且一定有两个黑色子结点)。右旋父结点，兄弟结点继承parent的颜色(黑色) -> 当前结点位置变为父结点，这个位置的黑高+1，兄弟结点原来位置的黑高不变 -> 当前结点位置的黑高+1，兄弟结点原来位置的黑高不变 -> 但是父结点旋转下溢后，兄弟结点的某一黑子子结点会变成父结点的子结点，删除currentNode，黑高平衡被打破，仍然需要调整 -> 因为当前结点原来位置(现在的父结点位置)的黑高已经+1，所以我们现在需要对其-1后继续调整。根据该原因，我们可以发现旋转后的结果表现为parent不能新增直连黑色子结点(除currentNode外)
            if(leftSiblingNode.color == RBTreeNode.RED){
                // 右旋父结点
                rightRotate(parent);
                // 变色
                leftSiblingNode.color = RBTreeNode.BLACK;
                parent.color = RBTreeNode.RED;
                // 继续调整currentNode
                adjustBeforeRemoveByAskHelpToSibling(currentNode);
                return;
            } else {
                // 2.2.2 如果兄弟结点是黑色结点(父结点颜色未知，且兄弟结点可能有红色子结点，目的使借用红色结点和父结点变色使当前结点黑高+1)
                if (leftSiblingNode.leftChild != null && leftSiblingNode.leftChild.color == RBTreeNode.RED){
                    // 2.2.2.1 如果兄弟结点是黑色结点，且有左侧红色子结点。右旋父结点，兄弟结点继承parent的颜色，父结点变黑，左侧红色子结点继承兄弟结点的颜色(黑色) -> 当前结点位置的黑高+1，兄弟结点原来位置的黑高不变，parent没有新增直连黑色子结点 -> 调整结束
                    // 获取兄弟结点的左侧红色子结点
                    RBTreeNode<K, V> leftSiblingNode_leftChild = leftSiblingNode.leftChild;
                    // 右旋父结点
                    rightRotate(parent);
                    // 变色
                    leftSiblingNode.color = parent.color;
                    parent.color = RBTreeNode.BLACK;
                    leftSiblingNode_leftChild.color = RBTreeNode.BLACK;
                    return;
                } else if (leftSiblingNode.rightChild != null && leftSiblingNode.rightChild.color == RBTreeNode.RED) {
                    // 2.2.2.2 如果兄弟结点是黑色结点，且有右侧红色子结点。则左旋兄弟结点，右旋父结点，右侧红色子结点继承parent的颜色，父结点变黑 -> 当前结点位置的黑高+1，兄弟结点原来位置的黑高不变，parent没有新增直连黑色子结点 -> 调整结束
                    // 获取兄弟结点的右侧红色子结点
                    RBTreeNode<K, V> leftSiblingNode_rightChild = leftSiblingNode.rightChild;
                    // 左旋兄弟结点
                    leftRotate(leftSiblingNode);
                    // 右旋父结点
                    rightRotate(parent);
                    // 变色
                    leftSiblingNode_rightChild.color = parent.color;
                    parent.color = RBTreeNode.BLACK;
                    return;
                }else {
                    // 2.2.2.3 如果兄弟结点是黑色结点，且没有红色子结点，则不能向兄弟结点借用结点使当前结点黑高+1，则兄弟结点需要与当前结点维持同一黑高，目的转为使父结点黑高+1。
                    // 2.2.2.3.1 如果兄弟结点是黑色结点，且没有红色子结点，且父结点颜色为红色。兄弟结点变红，父结点直接变为黑色 -> 父结点黑高+1 -> 调整结束
                    if(parent.color == RBTreeNode.RED){
                        // 变色
                        leftSiblingNode.color = RBTreeNode.RED;
                        parent.color = RBTreeNode.BLACK;
                        return;
                    }else {
                        // 2.2.2.3.2 如果兄弟结点是黑色结点，且没有右侧红色子结点，且父结点颜色为黑色。兄弟结点变红 -> 继续调整父结点
                        leftSiblingNode.color = RBTreeNode.RED;
                        // 继续向上调整
                        adjustBeforeRemoveByAskHelpToSibling(parent);
                    }
                }
            }
        }
    }

    /**
     * 交换两个结点的entry
     *
     * @param node1
     * @param node2
     */
    private void swapEntry(RBTreeNode<K, V> node1, RBTreeNode<K, V> node2) {
        Entry<K, V> temp = node1.entry;
        node1.entry = node2.entry;
        node2.entry = temp;
    }

    /**
     * 查找给定结点中小于key的最大结点，即key的前驱结点
     *
     * @param currentNode
     * @param key
     * @return
     */
    private RBTreeNode<K, V> findPredecessorNode(RBTreeNode<K, V> currentNode, K key) {
        // 找到前驱结点的入口结点
        RBTreeNode<K, V> startNode = currentNode.leftChild;
        // 遍历循环查找前驱结点
        RBTreeNode<K, V> loopNode = startNode;
        while (loopNode != null && loopNode.rightChild != null) {
            // 找到最右子结点进行遍历
            loopNode = loopNode.rightChild;
        }
        return loopNode;
    }

    /**
     * 查找给定结点中大于key的最小结点，即key的后继结点
     *
     * @param currentNode
     * @param key
     * @return
     */
    private RBTreeNode<K, V> findSuccessorNode(RBTreeNode<K, V> currentNode, K key) {
        // 找到后驱结点的入口结点
        RBTreeNode<K, V> startNode = currentNode.rightChild;
        // 遍历循环查找后驱结点
        RBTreeNode<K, V> loopNode = startNode;
        while (loopNode != null && loopNode.leftChild != null) {
            // 找到最左子结点进行遍历
            loopNode = loopNode.leftChild;
        }
        return loopNode;
    }

    /**
     * 查找对应元素，如果存在就返回其本身，否则返回null
     *
     * @param key
     * @return
     */
    public V search(K key) {
        if (key == null) {
            throw new RBTreeException("键为空");
        }
        return search(root, key);
    }

    /**
     * 在结点中查找对应元素，如果存在就返回其本身，否则返回null，使用循环方式查询
     *
     * @param rootNode
     * @param key
     * @return
     */
    private V search(RBTreeNode<K, V> rootNode, K key) {
        if (rootNode == null) {
            return null;
        }

        // 找到查找位置
        RBTreeNode<K, V> currentNode = rootNode;
        while (currentNode != null) {
            if (key.compareTo(currentNode.entry.getKey()) < 0) {
                currentNode = currentNode.leftChild;
            } else if (key.compareTo(currentNode.entry.getKey()) > 0) {
                currentNode = currentNode.rightChild;
            } else {
                // 如果元素存在就返回
                return currentNode.entry.getValue();
            }
        }
        // 如果元素不存在，则返回null
        return null;
    }


    /**
     * 在插入结点后，调整红黑树的性质
     *
     * @param currentNode
     */
    private void adjustAfterInsertIfNecessary(RBTreeNode<K, V> currentNode) {
        /**
         * TODO:红黑树本质其实是一颗2-3-4树(即4阶B树)
         *      1.聚焦黑色结点，将黑色结点及其红色子结点看成一个整体，这个整体就是4阶B树的一个结点，其中黑色结点是核心关键字，上溢或下溢时都只会对黑色结点进行移动
         *      2.通过上面一句话分析，红黑树变成4阶B树后，主要有4大类结点：
         *        (1) 黑色结点没有红色子结点，整体记为：黑
         *        (2) 黑色结点只有右侧红色子结点，整体记为：黑-红
         *        (3) 黑色结点只有左侧红色子结点，整体记为：红-黑
         *        (4) 黑色结点有左右红色子结点，整体记为：红-黑-红
         *      3.通过上面分析，红黑树的插入操作可以类似看成是4阶B树的插入操作
         *      4.因为红黑树的实际插入动作是在叶子结点中进行的，所以执行插入动作时，我们主要聚焦对应插入位置叶子结点的对应4阶B树结点，这样插入操作就可以分为4大类
         *        (1) 插入位置对应的4阶B树结点为"黑"
         *            因为该结点的关键字数量小于4阶B树的最大关键字数量，所以插入操作不会导致该结点的关键字数量溢出，在B树中，这种操作不需要修复。在红黑树的性质，因为插入结点为红色，没有"红红相连"破坏红黑树性质，所以不需要修复
         *        (2) 插入位置对应的4阶B树结点为"黑-红"
         *            因为该结点的关键字数量小于4阶B树的最大关键字数量，所以插入操作不会导致该结点的关键字数量溢出，在B树中，这种操作不需要修复。如果插入在了黑色结点上，则不需要修复。如果插入在了红色结点上，"红红相连"破坏了红黑树的性质，为了维护红黑树的性质，则需要对相关结点进行旋转变色操作进行调整。
         *            主要修复操作：完成插入操作后，该插入位置对应的4阶B树结点关键字数量增1，变为3。对应旋转变色的目的是，找到其中对应中间大小的关键字，使其变为黑色核心结点，其他两个关键字变为红色
         *        (3) 插入位置对应的4阶B树结点为"红-黑"
         *            因为该结点的关键字数量小于4阶B树的最大关键字数量，所以插入操作不会导致该结点的关键字数量溢出，在B树中，这种操作不需要修复。如果插入在了黑色结点上，则不需要修复。如果插入在了红色结点上，"红红相连"破坏了红黑树的性质，为了维护红黑树的性质，则需要对相关结点进行旋转变色操作进行调整。
         *            主要修复操作：完成插入操作后，该插入位置对应的4阶B树结点关键字数量增1，变为3。对应旋转变色的目的是，找到其中对应中间大小的关键字，使其变为黑色核心结点，其他两个关键字变为红色
         *        (4) 插入位置对应的4阶B树结点为"红-黑-红"
         *            因为该结点的关键字数量已经达到4阶B树的最大关键字数量，所以插入操作会导致该结点的关键字数量溢出，根据B树的修复操作，则需要分裂该结点，并将核心关键字上溢，然后继续向上调整修复树形结构
         *            主要修复操作：黑色结点的左右红色子结点变黑，黑色结点变红并上溢，继续向上调整修复树形结构
         *
         */

        RBTreeNode<K, V> parent = currentNode.getParent();
        // 1. 如果当前结点是根结点，则直接染黑
        if (parent == null) {
            currentNode.color = RBTreeNode.BLACK;
            return;
        } else {
            // 2.如果当前结点是非根节点，需要根据上述内容分类讨论处理
            // 2.1 插入位置是黑色结点，这类情况可能是，情况(1)插入位置对应的4阶B树结点为"黑"，情况(2)插入位置对应的4阶B树结点为"黑-红"，且插入在了黑色结点上，情况(3)插入位置对应的4阶B树结点为"红-黑"，且插入在了黑色结点上，这些情况都不需要调整，直接返回
            if (parent.color == RBTreeNode.BLACK) {
                return;
            } else if (parent.color == RBTreeNode.RED) {
                // 2.2 插入位置是红色结点，这类情况可能是情况(2)，情况(3)，情况(4)，下面进行分类讨论
                // 获取新插入结点的祖父结点，祖父结点一定是黑色结点，且对应4阶B树结点中的核心关键字
                RBTreeNode<K, V> grandParent = parent.getParent();
                // 2.2.1 插入位置对应的4阶B树结点为"黑-红"，且插入在了红色结点上，"红红相连"破坏了红黑树的性质，为了维护红黑树的性质，则需要对相关结点进行旋转变色操作进行调整
                if (grandParent.rightChild == parent && (grandParent.leftChild == null || grandParent.leftChild.color == RBTreeNode.BLACK)) {
                    // 2.2.1.1 插入位置在红色结点的左侧
                    if (parent.leftChild == currentNode) {
                        // 右旋父结点
                        rightRotate(parent);
                        // 左旋祖父结点
                        leftRotate(grandParent);
                        /**
                         *   旋转示意图如下：
                         *
                         *   grandParent(黑色)                                    grandParent                                                  currentNode(黑色)
                         *        \                                                 \                                                         /           \
                         *         \                                                 \                                                       /             \
                         *          \                                                 \                                                     /               \
                         *          parent(红色)          ----------------------->    currentNode        ----------------------->     grandParent(红色)     parent(红色)
                         *            /                                                 \
                         *           /                                                   \
                         *          /                                                     \
                         *     currentNode(红色)                                            parent
                         *
                         *   为了维护红黑树原本的性质，grandParent变为红色，parent颜色不变(红色)，currentNode继承grandParent原来的颜色(黑色)
                         */

                        // 变色操作
                        grandParent.color = RBTreeNode.RED;
                        parent.color = RBTreeNode.RED;
                        currentNode.color = RBTreeNode.BLACK;

                        // 由于没有发生上溢，所以不需要继续向上调整修复树形结构，直接返回
                        return;
                    } else {
                        // 2.2.1.2 插入位置在红色结点的右侧
                        // 左旋祖父结点
                        leftRotate(grandParent);
                        /**
                         *   旋转示意图如下：
                         *
                         *   grandParent(黑色)                                                                  parent(黑色)
                         *        \                                                                           /          \
                         *         \                                                                         /            \
                         *          \                                                                       /              \
                         *          parent(红色)                ----------------------->             grandParent(红色)     currentNode(红色)
                         *            \
                         *             \
                         *              \
                         *            currentNode(红色)
                         *
                         *   为了维护红黑树原本的性质，grandParent变为红色，parent继承grandParent原来的颜色(黑色)，currentNode继承parent原来的颜色(红色)
                         */

                        // 变色操作
                        grandParent.color = RBTreeNode.RED;
                        parent.color = RBTreeNode.BLACK;
                        currentNode.color = RBTreeNode.RED;

                        // 由于没有发生上溢，所以不需要继续向上调整修复树形结构，直接返回
                        return;
                    }
                } else if (grandParent.leftChild == parent && (grandParent.rightChild == null || grandParent.rightChild.color == RBTreeNode.BLACK)) {
                    // 2.2.2 插入位置对应的4阶B树结点为"红-黑"，且插入在了红色结点上，"红红相连"破坏了红黑树的性质，为了维护红黑树的性质，则需要对相关结点进行旋转变色操作进行调整
                    // 2.2.2.1 插入位置在红色结点的左侧
                    if (parent.leftChild == currentNode) {
                        // 右旋祖父结点
                        rightRotate(grandParent);
                        /**
                         *   旋转示意图如下：
                         *
                         *           grandParent(黑色)                                       parent(黑色)
                         *               /                                                 /            \
                         *              /                                                 /              \
                         *             /                                                 /                \
                         *          parent(红色)        ----------------------->   currentNode(红色)   grandParent(红色)
                         *            /
                         *           /
                         *          /
                         *     currentNode(红色)
                         *
                         *   为了维护红黑树原本的性质，grandParent变为红色，parent颜色继承grandParent原来的颜色(黑色)，currentNode继承parent原来的颜色(红色)
                         */

                        // 变色操作
                        grandParent.color = RBTreeNode.RED;
                        parent.color = RBTreeNode.BLACK;
                        currentNode.color = RBTreeNode.RED;

                        // 由于没有发生上溢，所以不需要继续向上调整修复树形结构，直接返回
                        return;
                    } else {
                        // 2.2.2.2 插入位置在红色结点的右侧
                        // 左旋父结点
                        leftRotate(parent);
                        // 右旋祖父结点
                        rightRotate(grandParent);
                        /**
                         *   旋转示意图如下：
                         *
                         *           grandParent(黑色)                                       grandParent                                        currentNode(黑色)
                         *               /                                                     /                                               /            \
                         *              /                                                     /                                               /              \
                         *             /                                                     /                                               /                \
                         *          parent(红色)          ----------------------->      currentNode         ----------------------->      parent(红色)     grandParent(红色)
                         *             \                                                   /
                         *              \                                                 /
                         *               \                                               /
                         *           currentNode(红色)                                 parent
                         *
                         *   为了维护红黑树原本的性质，grandParent变为红色，parent颜色不变(红色)，currentNode继承grandParent原来的颜色(黑色)
                         */

                        // 变色操作
                        grandParent.color = RBTreeNode.RED;
                        parent.color = RBTreeNode.RED;
                        currentNode.color = RBTreeNode.BLACK;

                        // 由于没有发生上溢，所以不需要继续向上调整修复树形结构，直接返回
                        return;
                    }
                } else {
                    // 2.2.3 插入位置对应的4阶B树结点为"红-黑-红"，且插入在了红色结点上，"红红相连"破坏了红黑树的性质，为了维护红黑树的性质，则需要对相关结点进行旋转变色操作进行调整
                    // 上溢黑色结点(grandParent)，黑色结点左右红色子结点变黑，黑色结点边红色，当前结点为红色，继续向上调整修复树形结构
                    // 只有变色操作
                    grandParent.leftChild.color = RBTreeNode.BLACK;
                    grandParent.rightChild.color = RBTreeNode.BLACK;
                    grandParent.color = RBTreeNode.RED;
                    currentNode.color = RBTreeNode.RED;
                    // 继续向上调整修复树形结构，TODO:注意这里调整的是grandParent
                    adjustAfterInsertIfNecessary(grandParent);
                }
            }
        }
    }

    /**
     * 左旋操作，操作结点必须有右孩子结点，不然无法进行左旋操作
     *
     * @param currentNode
     */
    private void leftRotate(RBTreeNode<K, V> currentNode) {
        // 获取当前结点的父结点
        RBTreeNode<K, V> parent = currentNode.getParent();
        // 获取当前结点的右孩子结点
        RBTreeNode<K, V> rightChild = currentNode.rightChild;
        // 1.当前结点是根结点，则直接将当前结点的右孩子结点变为根结点
        if (parent == null) {
            // 将右孩子结点变为根结点
            root = rightChild;
            // 设置右孩子结点的父亲结点为null
            rightChild.parent = null;
            // 调整右孩子的左孩子结点，移动到当前结点的右孩子上
            currentNode.rightChild = rightChild.leftChild;
            // 如果右孩子的左孩子结点不为空，同时更新其父结点为当前结点
            if (rightChild.leftChild != null) {
                rightChild.leftChild.parent = currentNode;
            }
            // 将当前结点的父亲结点变为右孩子结点
            rightChild.leftChild = currentNode;
            currentNode.parent = rightChild;
        } else {
            // 2.当前结点不是根结点，则需要将当前结点的右孩子结点变为当前结点的父结点
            // 2.1 当前结点是父结点的左孩子
            if (currentNode.isLeftChild()) {
                // 更新父结点的左孩子
                parent.leftChild = rightChild;
                rightChild.parent = parent;
                // 调整右孩子的左孩子结点，移动到当前结点的右孩子上
                currentNode.rightChild = rightChild.leftChild;
                // 如果右孩子的左孩子结点不为空，同时更新其父结点为当前结点
                if (rightChild.leftChild != null) {
                    rightChild.leftChild.parent = currentNode;
                }
                // 将当前结点的父亲结点变为右孩子结点
                rightChild.leftChild = currentNode;
                currentNode.parent = rightChild;
            } else {
                // 2.2 当前结点是父结点的右孩子
                // 更新父结点的右孩子
                parent.rightChild = rightChild;
                rightChild.parent = parent;
                // 调整右孩子的左孩子结点，移动到当前结点的右孩子上
                currentNode.rightChild = rightChild.leftChild;
                // 如果右孩子的左孩子结点不为空，同时更新其父结点为当前结点
                if (rightChild.leftChild != null) {
                    rightChild.leftChild.parent = currentNode;
                }
                // 将当前结点的父亲结点变为右孩子结点
                rightChild.leftChild = currentNode;
                currentNode.parent = rightChild;
            }
        }
    }

    /**
     * 右旋操作，操作结点必须有左孩子结点，不然无法进行左旋操作
     *
     * @param currentNode
     */
    private void rightRotate(RBTreeNode<K, V> currentNode) {
        // 获取当前结点的父结点
        RBTreeNode<K, V> parent = currentNode.getParent();
        // 获取当前结点的左孩子结点
        RBTreeNode<K, V> leftChild = currentNode.leftChild;
        // 1.当前结点是根结点，则直接将当前结点的左孩子结点变为根结点
        if (parent == null) {
            // 将左孩子结点变为根结点
            root = leftChild;
            // 设置左孩子结点的父亲结点为null
            leftChild.parent = null;
            // 调整左孩子的右孩子结点，移动到当前结点的左孩子上
            currentNode.leftChild = leftChild.rightChild;
            // 如果左孩子的右孩子结点不为空，同时更新其父结点为当前结点
            if (leftChild.rightChild != null) {
                leftChild.rightChild.parent = currentNode;
            }
            // 将当前结点的父亲结点变为左孩子结点
            leftChild.rightChild = currentNode;
            currentNode.parent = leftChild;
        } else {
            // 2.当前结点不是根结点，则需要将当前结点的左孩子结点变为当前结点的父结点
            // 2.1 当前结点是父结点的左孩子
            if (currentNode.isLeftChild()) {
                // 更新父结点的左孩子
                parent.leftChild = leftChild;
                leftChild.parent = parent;
                // 调整左孩子的右孩子结点，移动到当前结点的左孩子上
                currentNode.leftChild = leftChild.rightChild;
                // 如果左孩子的右孩子结点不为空，同时更新其父结点为当前结点
                if (leftChild.rightChild != null) {
                    leftChild.rightChild.parent = currentNode;
                }
                // 将当前结点的父亲结点变为左孩子结点
                leftChild.rightChild = currentNode;
                currentNode.parent = leftChild;
            } else {
                // 2.2 当前结点是父结点的右孩子
                // 更新父结点的右孩子
                parent.rightChild = leftChild;
                leftChild.parent = parent;
                // 调整左孩子的右孩子结点，移动到当前结点的左孩子上
                currentNode.leftChild = leftChild.rightChild;
                // 如果左孩子的右孩子结点不为空，同时更新其父结点为当前结点
                if (leftChild.rightChild != null) {
                    leftChild.rightChild.parent = currentNode;
                }
                // 将当前结点的父亲结点变为左孩子结点
                leftChild.rightChild = currentNode;
                currentNode.parent = leftChild;
            }
        }
    }

    public void visualize() {
        if (root == null) {
            System.out.println("红黑树树为空");
            return;
        }
        printHelper(root, "\t");
    }

    private static void printHelper(RBTreeNode root, String start) {
        if (root == null) {
            return;
        }
        String mid = start.substring(0, start.lastIndexOf("\t")) + "└---";
        System.out.println(mid + root);
        printHelper(root.leftChild, start + "\t");
        printHelper(root.rightChild, start + "\t");
    }
}
