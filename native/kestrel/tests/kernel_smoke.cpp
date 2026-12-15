// SPDX-License-Identifier: GPL-3.0-or-later
#include "kestrel/kernel.hpp"

#include <cassert>
#include <cstdint>
#include <vector>

int main() {
    kestrel::Kernel kernel;
    const auto task = kernel.create_task();
    assert(task != 0);

    assert(kernel.map_memory(task, 0x1000, 0x1000) == kestrel::Status::Ok);
    const kestrel::Bytes input{0x10, 0x20, 0x30, 0x40};
    assert(kernel.write_memory(task, 0x1010, input) == kestrel::Status::Ok);
    const auto output = kernel.read_memory(task, 0x1010, input.size());
    assert(output && *output == input);
    assert(kernel.map_memory(task, 0x1000, 0x1000) == kestrel::Status::AlreadyMapped);

    const auto port = kernel.create_port(task);
    assert(port != 0);
    assert(kernel.send_message(task, port, kestrel::Message{7, input}) == kestrel::Status::Ok);
    const auto message = kernel.receive_message(task, port);
    assert(message && message->id == 7 && message->payload == input);
    assert(!kernel.receive_message(task, port));

    kernel.register_syscall(42, [](kestrel::TaskId, const std::vector<std::uint64_t>& args) {
        return args.empty() ? 0 : static_cast<std::int64_t>(args[0] + 1);
    });
    assert(kernel.dispatch(task, 42, {41}) == 42);
    assert(kernel.dispatch(task, 999, {}) ==
           static_cast<std::int64_t>(kestrel::Status::NotImplemented));
    return 0;
}
