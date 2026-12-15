// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once

#include <cstddef>
#include <cstdint>
#include <deque>
#include <functional>
#include <map>
#include <mutex>
#include <optional>
#include <unordered_map>
#include <vector>

namespace kestrel {

using TaskId = std::uint64_t;
using PortName = std::uint32_t;
using Address = std::uint64_t;
using Bytes = std::vector<std::uint8_t>;

enum class Status : std::int32_t {
    Ok = 0,
    InvalidArgument = -1,
    NotFound = -2,
    AlreadyMapped = -3,
    OutOfMemory = -4,
    QueueFull = -5,
    QueueEmpty = -6,
    NotImplemented = -38
};

struct Message {
    std::uint32_t id{};
    Bytes payload;
};

class VirtualMemory {
public:
    explicit VirtualMemory(std::size_t page_size = 4096);

    Status map(Address base, std::size_t size);
    Status write(Address address, const Bytes& data);
    std::optional<Bytes> read(Address address, std::size_t size) const;
    std::size_t mapped_bytes() const;

private:
    struct Region {
        Address base{};
        Bytes bytes;
    };

    std::size_t page_size_;
    std::map<Address, Region> regions_;
};

class MachPort {
public:
    explicit MachPort(std::size_t capacity = 64);

    Status send(Message message);
    std::optional<Message> receive();
    std::size_t queued() const;

private:
    std::size_t capacity_;
    mutable std::mutex mutex_;
    std::deque<Message> queue_;
};

class Kernel {
public:
    using SyscallHandler =
        std::function<std::int64_t(TaskId, const std::vector<std::uint64_t>&)>;

    TaskId create_task();
    Status map_memory(TaskId task, Address base, std::size_t size);
    Status write_memory(TaskId task, Address address, const Bytes& data);
    std::optional<Bytes> read_memory(TaskId task, Address address, std::size_t size) const;

    PortName create_port(TaskId task);
    Status send_message(TaskId task, PortName port, Message message);
    std::optional<Message> receive_message(TaskId task, PortName port);

    void register_syscall(std::uint64_t number, SyscallHandler handler);
    std::int64_t dispatch(TaskId task, std::uint64_t number,
                          const std::vector<std::uint64_t>& arguments) const;

private:
    struct Task {
        VirtualMemory memory;
        std::unordered_map<PortName, MachPort> ports;
    };

    mutable std::mutex mutex_;
    std::unordered_map<TaskId, Task> tasks_;
    std::unordered_map<std::uint64_t, SyscallHandler> syscalls_;
    TaskId next_task_{1};
    PortName next_port_{1};
};

} // namespace kestrel
