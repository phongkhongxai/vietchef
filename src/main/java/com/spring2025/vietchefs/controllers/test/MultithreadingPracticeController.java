package com.spring2025.vietchefs.controllers.test;

import com.spring2025.vietchefs.services.impl.MultithreadingPracticeService;
import com.spring2025.vietchefs.services.impl.MultithreadingPracticeService.CounterResult;
import com.spring2025.vietchefs.services.impl.MultithreadingPracticeService.CpuBoundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v2/thread")
@RequiredArgsConstructor
public class MultithreadingPracticeController {

    private final MultithreadingPracticeService threadService;

    // Practice: race condition. Goi nhieu lan se thay actual co the khac expected.
    @GetMapping("/race-condition")
    public CounterResult raceCondition() throws InterruptedException {
        return threadService.raceConditionDemo();
    }

    // Practice: dung synchronized de bao ve shared data.
    @GetMapping("/synchronized")
    public CounterResult synchronizedDemo() throws InterruptedException {
        return threadService.synchronizedDemo();
    }

    // Practice: dung AtomicInteger cho counter don gian.
    @GetMapping("/atomic")
    public CounterResult atomicDemo() throws InterruptedException {
        return threadService.atomicDemo();
    }

    // Practice: ExecutorService + Callable + Future.
    @GetMapping("/fixed-pool")
    public List<String> fixedPool() throws InterruptedException {
        return threadService.fixedThreadPoolDemo();
    }

    // Practice: so sanh Runnable va Callable.
    @GetMapping("/runnable-vs-callable")
    public List<String> runnableVsCallable() throws InterruptedException {
        return threadService.runnableVsCallableDemo();
    }

    // Practice: CompletableFuture de chay cac task doc lap song song.
    @GetMapping("/completable-future")
    public List<String> completableFuture() {
        return threadService.completableFutureDemo();
    }

    // Practice: I/O-bound task nhu goi DB/API/Redis.
    @GetMapping("/io-bound-fixed-pool")
    public List<String> ioBoundFixedPool() throws InterruptedException {
        return threadService.ioBoundWithFixedThreadPoolDemo();
    }

    // Practice: CPU-bound task nen dung pool gan bang so CPU cores.
    @GetMapping("/cpu-bound")
    public CpuBoundResult cpuBound() throws InterruptedException {
        return threadService.cpuBoundDemo();
    }

    // Quick notes: cac y nen hoc thuoc de tra loi phong van fresher.
    @GetMapping("/interview-notes")
    public List<String> interviewNotes() {
        return threadService.interviewNotes();
    }
}
