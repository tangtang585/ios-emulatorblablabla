// SPDX-License-Identifier: GPL-3.0-or-later
#include "kestrel/kernel.hpp"

#include <algorithm>
#include <iterator>
#include <limits>
#include <utility>

namespace kestrel {
namespace {
bool valid_range(Address base, std::size_t size) {
    return size > 0 && base <= std::numeric_limits<Address>::max() - size;
}
}

VirtualMemory::VirtualMemory(std::size_t page_size) : page_size_(page_size) {}

Status VirtualMemory::map(Address base, std::size_t size) {
    if (page_size_ == 0 || base % page_size_ != 0 || size == 0 ||
        size % page_size_ != 0 || !valid_range(base, size)) {
        return Status::InvalidArgument;
    }

    const Address end = base + size;
    auto next = regions_.lower_bound(base);
    if (next != regions_.end() && next->first < end) {
        return Status::AlreadyMapped;
    }
    if (next != regions_.begin()) {
        const auto previous = std::prev(next);
        if (previous->first + previous->second.bytes.size() > base) {
            return Status::AlreadyMapped;
        }
    }

    try {
        Region region{base, Bytes(size, 0)};
        regions_.emplace(base, std::move(region));
    } catch (...) {
        return Status::OutOfMemory;
    }
    return Status::Ok;
}

Status VirtualMemory::write(Address address, const Bytes& data) {
    if (data.empty() || !valid_range(address, data.size())) {
        return Status::InvalidArgument;
    }
    auto it = regions_.upper_bound(address);
    if (it == regions_.begin()) return Status::NotFound;
    --it;

    const Address offset = address - it->second.base;
    if (offset > it->second.bytes.size() ||
        data.size() > it->second.bytes.size() - static_cast<std::size_t>(offset)) {
        return Status::NotFound;
    }
    std::copy(data.begin(), data.end(), it->second.bytes.begin() + static_cast<std::ptrdiff_t>(offset));
    return Status::Ok;
}

std::optional<Bytes> VirtualMemory::read(Address address, std::size_t size) const {
    if (size == 0 || !valid_range(address, size)) return std::nullopt;
    auto it = regions_.upper_bound(address);
    if (it == regions_.begin()) return std::nullopt;
    --it;

    const Address offset = address - it->second.base;
    if (offset > it->second.bytes.size() ||
        size > it->second.bytes.size() - static_cast<std::size_t>(offset)) {
        return std::nullopt;
    }
    const auto first = it->second.bytes.begin() + static_cast<std::ptrdiff_t>(offset);
    return Bytes(first, first + static_cast<std::ptrdiff_t>(size));
}

std::size_t VirtualMemory::mapped_bytes() const {
    std::size_t total = 0;
    for (const auto& [base, region] : regions_) {
        (void)base;
        total += region.bytes.size();
    }
    return total;
}

MachPort::MachPort(std::size_t capacity) : capacity_(capacity) {}

Status MachPort::send(Message message) {
    std::lock_guard lock(mutex_);
    if (queue_.size() >= capacity_) return Status::QueueFull;
    queue_.push_back(std::move(message));
    return Status::Ok;
}

std::optional<Message> MachPort::receive() {
    std::lock_guard lock(mutex_);
    if (queue_.empty()) return std::nullopt;
    Message message = std::move(queue_.front());
    queue_.pop_front();
    return message;
}

std::size_t MachPort::queued() const {
    std::lock_guard lock(mutex_);
    return queue_.size();
}

TaskId Kernel::create_task() {
    std::lock_guard lock(mutex_);
    const TaskId id = next_task_++;
    tasks_.try_emplace(id);
    return id;
}

Status Kernel::map_memory(TaskId task, Address base, std::size_t size) {
    std::lock_guard lock(mutex_);
    auto it = tasks_.find(task);
    if (it == tasks_.end()) return Status::NotFound;
    return it->second.memory.map(base, size);
}

Status Kernel::write_memory(TaskId task, Address address, const Bytes& data) {
    std::lock_guard lock(mutex_);
    auto it = tasks_.find(task);
    if (it == tasks_.end()) return Status::NotFound;
    return it->second.memory.write(address, data);
}

std::optional<Bytes> Kernel::read_memory(TaskId task, Address address, std::size_t size) const {
    std::lock_guard lock(mutex_);
    auto it = tasks_.find(task);
    if (it == tasks_.end()) return std::nullopt;
    return it->second.memory.read(address, size);
}

PortName Kernel::create_port(TaskId task) {
    std::lock_guard lock(mutex_);
    auto it = tasks_.find(task);
    if (it == tasks_.end()) return 0;
    const PortName name = next_port_++;
    it->second.ports.try_emplace(name);
    return name;
}

Status Kernel::send_message(TaskId task, PortName port, Message message) {
    std::lock_guard lock(mutex_);
    auto task_it = tasks_.find(task);
    if (task_it == tasks_.end()) return Status::NotFound;
    auto port_it = task_it->second.ports.find(port);
    if (port_it == task_it->second.ports.end()) return Status::NotFound;
    return port_it->second.send(std::move(message));
}

std::optional<Message> Kernel::receive_message(TaskId task, PortName port) {
    std::lock_guard lock(mutex_);
    auto task_it = tasks_.find(task);
    if (task_it == tasks_.end()) return std::nullopt;
    auto port_it = task_it->second.ports.find(port);
    if (port_it == task_it->second.ports.end()) return std::nullopt;
    return port_it->second.receive();
}

void Kernel::register_syscall(std::uint64_t number, SyscallHandler handler) {
    std::lock_guard lock(mutex_);
    syscalls_[number] = std::move(handler);
}

std::int64_t Kernel::dispatch(
    TaskId task, std::uint64_t number,
    const std::vector<std::uint64_t>& arguments) const {
    SyscallHandler handler;
    {
        std::lock_guard lock(mutex_);
        if (tasks_.find(task) == tasks_.end()) return static_cast<std::int64_t>(Status::NotFound);
        auto it = syscalls_.find(number);
        if (it == syscalls_.end()) return static_cast<std::int64_t>(Status::NotImplemented);
        handler = it->second;
    }
    return handler(task, arguments);
}

} // namespace kestrel
