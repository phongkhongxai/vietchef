package com.spring2025.vietchefs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class Main {

    static class Counter{
        private int count = 0;

        public void increment(){
            count++;
        }
        public int getCount(){
            return count;
        }
    }
    public static void main(String[] args) throws ExecutionException, InterruptedException {
        Counter counter = new Counter();
//        Thread t1 = new Thread(() -> {
//            for(int i = 0; i < 1000; i++){
//                counter.increment();
//            }
//        });
//        Thread t2 = new Thread(() -> {
//            for(int i = 0; i < 1000; i++){
//                counter.increment();
//            }
//        });
//
//        t1.start();
//        t2.start();
//
//        t1.join();
//        t2.join();
//        System.out.println(counter.getCount());
        ExecutorService executorService = Executors.newFixedThreadPool(3);
//
        for (int i = 0; i < 1000; i++) {
            executorService.execute(counter::increment);
        }
        executorService.shutdown();
        if(!executorService.awaitTermination(30, TimeUnit.SECONDS)){executorService.shutdownNow();}

        System.out.println(counter.getCount());
//        List<Future<Integer>>  futures = new ArrayList<>();
//        for (int i = 0; i < 10; i++) {
//            int taskId = i;
//
//            Future<Integer>  future = executorService.submit(() -> {
//                Thread.sleep(1000);
//                System.out.println("Task "+taskId+" run by "+ Thread.currentThread().getName());
//                return taskId*10;
//            });
//
//            futures.add(future);
//        }
//
//        for (Future<Integer>  future : futures) {
//            System.out.println("Result "+ future.get());
//        }
//

    }
}
