package com.spring2025.vietchefs.services.impl;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class MultithreadingPracticeService {

    private static final int THREAD_COUNT = 10;
    private static final int INCREMENTS_PER_THREAD = 10_000;
    private static final int EXPECTED_COUNT = THREAD_COUNT * INCREMENTS_PER_THREAD;

    /*
     * Interview hay hoi:
     * - Process vs Thread la gi?
     * - Race condition la gi?
     * - Tai sao count++ khong thread-safe?
     *
     * count++ nhin nhu 1 dong code, nhung thuc te gom 3 buoc:
     * 1. Doc gia tri count hien tai.
     * 2. Cong them 1.
     * 3. Ghi nguoc lai vao count.
     *
     * Khi nhieu thread lam 3 buoc nay cung luc, thread sau co the ghi de ket qua
     * cua thread truoc. Vi vay actual thuong nho hon expected.
     */
    public CounterResult raceConditionDemo() throws InterruptedException {
        UnsafeCounter counter = new UnsafeCounter();

        List<Thread> threads = createIncrementThreads(counter::increment);
        startAndWait(threads);

        return new CounterResult(
                "Race condition with normal int",
                EXPECTED_COUNT,
                counter.getCount(),
                "Normal int is not thread-safe because count++ is not atomic."
        );
    }

    /*
     * synchronized khoa method increment de moi lan chi co 1 thread duoc vao.
     *
     * Diem can noi khi phong van:
     * - Uu diem: de hieu, dam bao thread-safe.
     * - Nhuoc diem: thread phai cho nhau, co the cham hon neu lock qua rong.
     */
    public CounterResult synchronizedDemo() throws InterruptedException {
        SynchronizedCounter counter = new SynchronizedCounter();

        List<Thread> threads = createIncrementThreads(counter::increment);
        startAndWait(threads);

        return new CounterResult(
                "Fix race condition with synchronized",
                EXPECTED_COUNT,
                counter.getCount(),
                "synchronized makes increment atomic by allowing one thread at a time."
        );
    }

    /*
     * AtomicInteger dung CAS (Compare-And-Swap) nen phu hop cho bien dem don gian.
     *
     * Diem can noi khi phong van:
     * - AtomicInteger tot cho counter, flag, id sequence don gian.
     * - Neu logic gom nhieu bien / nhieu buoc nghiep vu, synchronized hoac Lock co
     *   the ro rang hon.
     */
    public CounterResult atomicDemo() throws InterruptedException {
        AtomicInteger counter = new AtomicInteger(0);

        List<Thread> threads = createIncrementThreads(counter::incrementAndGet);
        startAndWait(threads);

        return new CounterResult(
                "Fix race condition with AtomicInteger",
                EXPECTED_COUNT,
                counter.get(),
                "AtomicInteger is thread-safe for simple atomic operations."
        );
    }

    /*
     * ExecutorService giup quan ly thread tot hon viec new Thread lien tuc.
     *
     * Cau hoi hay gap:
     * - Runnable vs Callable khac nhau the nao?
     * - submit() tra ve gi?
     * - shutdown() va shutdownNow() khac nhau the nao?
     */
    public List<String> fixedThreadPoolDemo() throws InterruptedException {
        ExecutorService executorService = Executors.newFixedThreadPool(4);
        List<Future<String>> futures = new ArrayList<>();

        try {
            for (int i = 1; i <= 8; i++) {
                int taskId = i;

                Callable<String> task = () -> {
                    Thread.sleep(300);
                    return "Task " + taskId + " handled by " + Thread.currentThread().getName();
                };

                futures.add(executorService.submit(task));
            }

            List<String> results = new ArrayList<>();
            for (Future<String> future : futures) {
                results.add(getFutureResult(future));
            }
            return results;
        } finally {
            shutdownGracefully(executorService);
        }
    }

    /*
     * Runnable khong return value va khong throw checked exception truc tiep.
     * Callable co return value va co the throw checked exception.
     */
    public List<String> runnableVsCallableDemo() throws InterruptedException {
        ExecutorService executorService = Executors.newSingleThreadExecutor();

        try {
            Future<?> runnableFuture = executorService.submit(() ->
                    System.out.println("Runnable is running on " + Thread.currentThread().getName())
            );

            Future<String> callableFuture = executorService.submit(() ->
                    "Callable returned data from " + Thread.currentThread().getName()
            );

            return List.of(
                    "Runnable Future result: " + String.valueOf(runnableFuture.get()),
                    "Callable Future result: " + callableFuture.get()
            );
        } catch (ExecutionException e) {
            return List.of("Task failed: " + e.getCause().getMessage());
        } finally {
            shutdownGracefully(executorService);
        }
    }

    /*
     * CompletableFuture hay dung khi can chay nhieu viec doc lap song song,
     * vi du goi User API, Booking API, Payment API cung luc.
     *
     * join() giong get() o diem cho ket qua, nhung join() nem unchecked exception.
     */
    public List<String> completableFutureDemo() {
        CompletableFuture<String> userFuture =
                CompletableFuture.supplyAsync(() -> fakeApiCall("User API"));

        CompletableFuture<String> bookingFuture =
                CompletableFuture.supplyAsync(() -> fakeApiCall("Booking API"));

        CompletableFuture<String> paymentFuture =
                CompletableFuture.supplyAsync(() -> fakeApiCall("Payment API"));

        CompletableFuture.allOf(userFuture, bookingFuture, paymentFuture).join();

        return List.of(
                userFuture.join(),
                bookingFuture.join(),
                paymentFuture.join()
        );
    }

    /*
     * Java 17 chua co virtual thread on dinh nhu Java 21.
     * Voi I/O-bound task, co the dung fixed thread pool lon hon CPU cores vi thread
     * mat nhieu thoi gian de cho DB/API/Redis.
     */
    public List<String> ioBoundWithFixedThreadPoolDemo() throws InterruptedException {
        ExecutorService executorService = Executors.newFixedThreadPool(10);
        List<Future<String>> futures = new ArrayList<>();

        try {
            for (int i = 1; i <= 20; i++) {
                int taskId = i;
                futures.add(executorService.submit(() -> {
                    Thread.sleep(300);
                    return "I/O task " + taskId + " finished by " + Thread.currentThread().getName();
                }));
            }

            List<String> results = new ArrayList<>();
            for (Future<String> future : futures) {
                results.add(getFutureResult(future));
            }
            return results;
        } finally {
            shutdownGracefully(executorService);
        }
    }

    /*
     * CPU-bound task nen dung so thread gan bang so CPU cores.
     * Neu tao qua nhieu thread, CPU phai context switch nhieu hon va co the cham hon.
     */
    public CpuBoundResult cpuBoundDemo() throws InterruptedException {
        int cores = Runtime.getRuntime().availableProcessors();
        ExecutorService executorService = Executors.newFixedThreadPool(cores);
        List<Future<Long>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < cores; i++) {
                futures.add(executorService.submit(this::heavyCalculation));
            }

            long total = 0;
            for (Future<Long> future : futures) {
                total += getFutureValue(future);
            }

            return new CpuBoundResult(
                    cores,
                    total,
                    "For CPU-bound work, usually use a pool size close to available processors."
            );
        } finally {
            shutdownGracefully(executorService);
        }
    }

    public List<String> interviewNotes() {
        return List.of(
                "Thread is a unit of execution inside a process.",
                "Race condition happens when many threads access shared mutable data without proper coordination.",
                "synchronized protects a critical section by using a lock.",
                "AtomicInteger is good for simple atomic counters.",
                "Runnable has no return value; Callable returns a value and can throw checked exceptions.",
                "ExecutorService reuses threads and should be shutdown after use.",
                "Future.get() blocks until the task has a result.",
                "I/O-bound tasks wait a lot, so they can use more threads than CPU-bound tasks.",
                "CPU-bound tasks should usually use about the same number of threads as CPU cores."
        );
    }

    private List<Thread> createIncrementThreads(Runnable incrementTask) {
        List<Thread> threads = new ArrayList<>();

        for (int i = 0; i < THREAD_COUNT; i++) {
            Thread thread = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    incrementTask.run();
                }
            });
            threads.add(thread);
        }

        return threads;
    }

    private void startAndWait(List<Thread> threads) throws InterruptedException {
        for (Thread thread : threads) {
            thread.start();
        }

        for (Thread thread : threads) {
            thread.join();
        }
    }

    private String getFutureResult(Future<String> future) throws InterruptedException {
        try {
            return future.get();
        } catch (ExecutionException e) {
            return "Task failed: " + e.getCause().getMessage();
        }
    }

    private long getFutureValue(Future<Long> future) throws InterruptedException {
        try {
            return future.get();
        } catch (ExecutionException e) {
            throw new IllegalStateException("CPU task failed", e.getCause());
        }
    }

    private void shutdownGracefully(ExecutorService executorService) throws InterruptedException {
        executorService.shutdown();

        if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
            executorService.shutdownNow();
        }
    }

    private String fakeApiCall(String apiName) {
        try {
            Thread.sleep(500);
            return apiName + " success on " + Thread.currentThread().getName();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return apiName + " interrupted";
        }
    }

    private long heavyCalculation() {
        long sum = 0;

        for (long i = 0; i < 20_000_000L; i++) {
            sum += i;
        }

        return sum;
    }

    public record CounterResult(
            String topic,
            int expected,
            int actual,
            String interviewNote
    ) {
    }

    public record CpuBoundResult(
            int availableProcessors,
            long total,
            String interviewNote
    ) {
    }

    static class UnsafeCounter {
        private int count = 0;

        public void increment() {
            count++;
        }

        public int getCount() {
            return count;
        }
    }

    static class SynchronizedCounter {
        private int count = 0;

        public synchronized void increment() {
            count++;
        }

        public int getCount() {
            return count;
        }
    }
}
